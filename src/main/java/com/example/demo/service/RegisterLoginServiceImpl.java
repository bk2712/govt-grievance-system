package com.example.demo.service;

import com.example.demo.dao.EmailDetailsRepo;
import com.example.demo.dao.OtpDetailsRepo;
import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.entity.EmailDetails;
import com.example.demo.entity.OtpDetails;
import com.example.demo.entity.Users;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.beans.factory.annotation.Autowired;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static com.example.demo.entity.enums.OtpType.PASSWORD_RESET;

@Service
public class RegisterLoginServiceImpl implements RegisterLoginService{

    @Autowired
    UserRegLoginRepo userRegLoginRepo;

    @Autowired
    JwtServiceImpl jwtService;

    @Autowired
    EmailDetailsRepo emailDetailsRepo;

    @Autowired
    SendEmailServiceImpl emailService;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    OtpDetailsRepo otpDetailsRepo;

    @Autowired
    TemplateServiceImpl templateService;

    @Autowired
    private ResourceLoader resourceLoader;


    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

//    To-Do:: Move all these constants to some other service & create new class for email subjects and description
    private static final String EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$";
    private static final String PHONE_REGEX = "^[6-9]\\d{9}$";
    private static final String VERIFY_EMAIL_ENDPOINT= "http://localhost:8080/api/v1/user/verify-email?token=";
    private static final String VERIFY_EMAIL_SUBJECT= "Verify your email - Get Your DL Portal";


    private static final Logger LOG = LoggerFactory.getLogger(RegisterLoginServiceImpl.class);

    @Override
    @Transactional
    public ResponseEntity<?> registerUser(Users users) throws IOException {
        if(users.getEmail().matches(EMAIL_REGEX) && (users.getPhone() == null || users.getPhone().matches(PHONE_REGEX))){
            String hashedPassword = encoder.encode(users.getPassword());
            users.setPassword(hashedPassword);
            users.setCreatedAt(new Timestamp(System.currentTimeMillis()));
            Users savedUser = userRegLoginRepo.save(users);
            LOG.info("Saved user details: {}", savedUser);
            String userAuthToken= jwtService.generateToken(savedUser);
            EmailDetails ed= new EmailDetails();
            ed.setUser(savedUser);
            ed.setExpireAt(Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC).plusHours(24)));
            emailDetailsRepo.save(ed);
            String link = VERIFY_EMAIL_ENDPOINT + userAuthToken;
//            To-Do:: Fix this template to make it more configurable
//            populateEmailParamsAndShareEmail(savedUser.getEmail(), savedUser.getFirstname()+" "+savedUser.getLastname(), link, "templates/email_verification_template.html");
            String emailBody = buildEmailTemplate(savedUser, link);
            sendEmailAsync(savedUser.getEmail(), emailBody);
            return ResponseEntity.ok("Registration successful! Please check your email to verify your account.");
        }
        return ResponseEntity.status(400).body("Something went wrong!");
    }

//    private void populateEmailParamsAndShareEmail(String email, String name, String link, String template) throws IOException {
//        Map<String, String> emailParams= new HashMap<>();
//        emailParams.put("send_to", email);
//        emailParams.put("name", name);
//        emailParams.put("link", link);
//        ClassPathResource resource = new ClassPathResource(template);
//        String emailTemplate = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
//        String resolvedTemplate =
//                templateService.resolve(emailTemplate, emailParams);
//        emailService.sendHtmlEmailToUsers(VERIFY_EMAIL_SUBJECT, resolvedTemplate, email);
//    }

    private String buildEmailTemplate(Users user, String link) throws IOException {
        Map<String, String> emailParams = new HashMap<>();
        emailParams.put("send_to", user.getEmail());
        emailParams.put("name", user.getFirstname() + " " + user.getLastname());
        emailParams.put("link", link);

        Resource resource = resourceLoader.getResource("classpath:templates/email_verification_template.html");
        String emailTemplate = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        return templateService.resolve(emailTemplate, emailParams);
    }

    private void sendEmailAsync(String email, String body) {
        emailService.sendHtmlEmailToUsers(VERIFY_EMAIL_SUBJECT, body, email);
    }

    @Override
    public ResponseEntity<?> loginUser(Users users) {
        LOG.info("Login initiated");
        if(userRegLoginRepo.findIfUserExists(users.getEmail())){
            Users userFromDb= userRegLoginRepo.findByEmail(users.getEmail());
            LOG.info("User allowed: {} for:: {}", userFromDb.isEnabled(), userFromDb.getEmail());
            if (!userFromDb.isEnabled()) {
                return ResponseEntity.status(403).body("Please verify your email first before logging in.");
            }
            LOG.info("Please find the user by email: {}", userFromDb);
            String email= users.getEmail();
            String password= users.getPassword();
            LOG.info("User login is initiated : {}", userFromDb);
            if(passwordEncoder.matches(password, userFromDb.getPassword())) {
                String userAuthToken= jwtService.generateToken(userFromDb);
                Map<String, Object> response = new HashMap<>();
                response.put("message", "User logged in successfully");
                response.put("token", userAuthToken);
                return ResponseEntity.ok(response);
            }else return ResponseEntity.status(404).body("Either email or password is incorrect!");
        }
        return ResponseEntity.status(400).body("User does not exists!");
    }

    @Override
    public ResponseEntity<?> sendOtp(String email) {
        Users user= userRegLoginRepo.findByEmail(email);
        LOG.info("User exists while sharing otp: {}", user);
        if(user != null){
            // do not share otp with user until previous otp expires
            OtpDetails existingOtp = otpDetailsRepo.findTopByUsersOrderByExpirationTimeDesc(user);
            if (existingOtp != null && existingOtp.getExpirationTime().after(new Timestamp(System.currentTimeMillis()))) {
                return ResponseEntity.status(429).body("OTP already sent. Please check your email.");
            }
            Integer otp= generateOtp();
            OtpDetails resetpswdObj= new OtpDetails();
            resetpswdObj.setOtp(otp);
            resetpswdObj.setExpirationTime(new Timestamp(System.currentTimeMillis() + 5 * 60 * 1000));
            resetpswdObj.setUsers(user);
            resetpswdObj.setType(PASSWORD_RESET);

//            To-Do:: Make email configurable
            String emailSubject= "otp for setting password";
            String emailBody= "Hi! "+user.getFirstname()+" "+user.getLastname()+" here is the otp for setting password: "+ otp;
            EmailDetails ed= new EmailDetails();
            ed.setSubject(emailSubject);
            ed.setUser(user);
            ed.setDescription(emailBody);
            emailDetailsRepo.save(ed);
            emailService.sendEmailToUsers(emailSubject, emailBody,email);
            otpDetailsRepo.save(resetpswdObj);
            return ResponseEntity.ok("Otp is shared!");
        }
        return ResponseEntity.status(400).body("Invalid email!");
    }
    private Integer generateOtp() {
        Random random= new Random();
        return random.nextInt(1000, 99999);
    }

    @Override
    public ResponseEntity<?> verifyOtp(String email, OtpDetails otp) {
        Integer otpNum= otp.getOtp();
        OtpDetails otpDets= otpDetailsRepo.findByOtpAndEmail(otpNum, email);
        if(otpDets != null){
            Date expTime= otpDets.getExpirationTime();
            if(expTime.after(new Date(System.currentTimeMillis())))
                return ResponseEntity.ok("Otp is accepted!");
            return ResponseEntity.status(400).body("Otp is expired!");
        }
        return ResponseEntity.status(400).body("Invalid otp");
    }

    @Override
    public ResponseEntity<?> resetPassword(String email, Users users) {
        String newPswrd= encoder.encode(users.getPassword());
        Integer updatedRows= userRegLoginRepo.updateUserPswrd(newPswrd, email);
        if (updatedRows != 0) return ResponseEntity.ok("Password is updated successfully!");
        return ResponseEntity.status(400).body("Password is updated successfully!");
    }

    @Override
    public void invalidateToken(String token) {
        jwtService.logoutUser(token);
    }

    @Override
    public ResponseEntity<?> verifyUserForReg(String token) {
        String userId= jwtService.extractParticularClaim(token, claims -> claims.get("userId",String.class));
        EmailDetails ed = emailDetailsRepo.findByUserId(UUID.fromString(userId));

        if (ed.isUsed()) {
            return ResponseEntity.badRequest().body("Token already used");
        }
        if (ed.getExpireAt().before(Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC)))) {
            return ResponseEntity.badRequest().body("Token expired");
        }
        ed.setUsed(true);
        emailDetailsRepo.save(ed);
        userRegLoginRepo.updateActive(ed.getUser().getId(), true);
        return ResponseEntity.ok("Email verified successfully! You may now login.");
    }
}
