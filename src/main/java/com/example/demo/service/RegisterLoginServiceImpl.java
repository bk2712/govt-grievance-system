package com.example.demo.service;

import com.example.demo.config.properties.FrontendProperties;
import com.example.demo.config.properties.JwtProperties;
import com.example.demo.dao.EmailDetailsRepo;
import com.example.demo.dao.OtpDetailsRepo;
import com.example.demo.dao.UserRegLoginRepo;
import com.example.demo.dto.auth.LoginRequest;
import com.example.demo.dto.auth.LoginResponse;
import com.example.demo.dto.auth.OtpVerifyRequest;
import com.example.demo.dto.auth.PasswordResetRequest;
import com.example.demo.dto.auth.RegisterRequest;
import com.example.demo.dto.user.UserResponse;
import com.example.demo.entity.EmailDetails;
import com.example.demo.entity.OtpDetails;
import com.example.demo.entity.Users;
import com.example.demo.entity.enums.Role;
import com.example.demo.exception.BadRequestException;
import com.example.demo.exception.ConflictException;
import com.example.demo.exception.ForbiddenException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.exception.UnauthorizedException;
import com.example.demo.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.example.demo.entity.enums.OtpType.PASSWORD_RESET;

@Service
public class RegisterLoginServiceImpl implements RegisterLoginService {

    private static final Logger LOG = LoggerFactory.getLogger(RegisterLoginServiceImpl.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    // WHY: 24h is long enough for users who miss the email on arrival but short enough that a
    // leaked verification link isn't permanently exploitable.
    private static final int VERIFICATION_LINK_HOURS = 24;

    // WHY: 5 minutes matches banking-style OTP standards — long enough to switch to the email tab
    // and type the digits, short enough to limit brute-force window.
    private static final int OTP_VALIDITY_MINUTES = 5;

    private static final String VERIFY_EMAIL_SUBJECT = "Verify your email - Government Grievance System";

    private final UserRegLoginRepo userRegLoginRepo;
    private final JwtServiceImpl jwtService;
    private final EmailDetailsRepo emailDetailsRepo;
    private final SendEmailServiceImpl emailService;
    private final PasswordEncoder passwordEncoder;
    private final OtpDetailsRepo otpDetailsRepo;
    private final TemplateServiceImpl templateService;
    private final ResourceLoader resourceLoader;
    private final UserMapper userMapper;
    private final JwtProperties jwtProperties;
    private final FrontendProperties frontendProperties;

    public RegisterLoginServiceImpl(UserRegLoginRepo userRegLoginRepo,
                                    JwtServiceImpl jwtService,
                                    EmailDetailsRepo emailDetailsRepo,
                                    SendEmailServiceImpl emailService,
                                    PasswordEncoder passwordEncoder,
                                    OtpDetailsRepo otpDetailsRepo,
                                    TemplateServiceImpl templateService,
                                    ResourceLoader resourceLoader,
                                    UserMapper userMapper,
                                    JwtProperties jwtProperties,
                                    FrontendProperties frontendProperties) {
        this.userRegLoginRepo = userRegLoginRepo;
        this.jwtService = jwtService;
        this.emailDetailsRepo = emailDetailsRepo;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.otpDetailsRepo = otpDetailsRepo;
        this.templateService = templateService;
        this.resourceLoader = resourceLoader;
        this.userMapper = userMapper;
        this.jwtProperties = jwtProperties;
        this.frontendProperties = frontendProperties;
    }

    // ============ Register ================================================
    @Override
    @Transactional
    public ResponseEntity<?> registerUser(RegisterRequest request) throws IOException {
        if (userRegLoginRepo.findIfUserExists(request.email())) {
            throw new ConflictException("A user with that email already exists.");
        }
        Users user = new Users();
        user.setEmail(request.email());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFirstname(request.firstname());
        user.setLastname(request.lastname());
        user.setPhone(request.phone());
        user.setDob(request.dob());
        user.setAddress(request.address());
        user.setCity(request.city());
        user.setState(request.state());
        user.setZip(request.zip());
        user.setRole(Role.CITIZEN);
        user.setEnabled(false);
        user.setCreatedAt(new Timestamp(System.currentTimeMillis()));
        Users saved = userRegLoginRepo.save(user);
        LOG.info("Registered user: id={} email={}", saved.getId(), saved.getEmail());

        String verifyToken = jwtService.generateToken(saved);

        EmailDetails ed = new EmailDetails();
        ed.setUser(saved);
        ed.setExpireAt(Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC).plusHours(VERIFICATION_LINK_HOURS)));
        ed.setSubject(VERIFY_EMAIL_SUBJECT);
        emailDetailsRepo.save(ed);

        String link = frontendProperties.baseUrl() + "/verify-email?token=" + verifyToken;
        String body = buildEmailTemplate(saved, link);
        emailService.sendHtmlEmailToUsers(VERIFY_EMAIL_SUBJECT, body, saved.getEmail());

        return ResponseEntity.ok(Map.of(
                "message", "Registration successful! Please check your email to verify your account."
        ));
    }

    private String buildEmailTemplate(Users user, String link) throws IOException {
        Map<String, String> params = new HashMap<>();
        params.put("send_to", user.getEmail());
        params.put("name", user.getFirstname() + " " + user.getLastname());
        params.put("link", link);
        Resource resource = resourceLoader.getResource("classpath:templates/email_verification_template.html");
        String template = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        return templateService.resolve(template, params);
    }

    // ============ Login ==================================================
    @Override
    public ResponseEntity<LoginResponse> loginUser(LoginRequest request) {
        Users user = userRegLoginRepo.findByEmail(request.email());
        if (user == null) {
            // WHY: identical error for missing user vs wrong password — prevents account enumeration.
            throw new UnauthorizedException("Invalid email or password.");
        }
        if (!user.isEnabled()) {
            throw new ForbiddenException("Please verify your email before logging in.");
        }
        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new UnauthorizedException("Invalid email or password.");
        }
        String token = jwtService.generateToken(user);
        UserResponse userDto = userMapper.toResponse(user);
        return ResponseEntity.ok(new LoginResponse(token, jwtProperties.expirationMs(), userDto));
    }

    // ============ Email verification =====================================
    @Override
    @Transactional
    public ResponseEntity<?> verifyUserForReg(String token) {
        String userIdStr;
        try {
            userIdStr = jwtService.extractParticularClaim(token, c -> c.get("userId", String.class));
        } catch (Exception ex) {
            throw new BadRequestException("Invalid or expired verification token.");
        }
        if (userIdStr == null) throw new BadRequestException("Invalid verification token.");
        UUID userId = UUID.fromString(userIdStr);
        EmailDetails ed = emailDetailsRepo.findByUserId(userId);
        if (ed == null) throw new ResourceNotFoundException("Verification record not found.");
        if (ed.isUsed()) throw new ConflictException("Token already used.");
        if (ed.getExpireAt().before(Timestamp.valueOf(LocalDateTime.now(ZoneOffset.UTC)))) {
            throw new BadRequestException("Token expired.");
        }
        ed.setUsed(true);
        emailDetailsRepo.save(ed);
        userRegLoginRepo.updateActive(ed.getUser().getId(), true);
        return ResponseEntity.ok(Map.of("message", "Email verified successfully! You may now log in."));
    }

    // ============ OTP flow ================================================
    @Override
    @Transactional
    public ResponseEntity<?> sendOtp(String email) {
        Users user = userRegLoginRepo.findByEmail(email);
        if (user == null) {
            // WHY: Return 200 for unknown emails too, to prevent account enumeration via the OTP endpoint.
            return ResponseEntity.ok(Map.of("message",
                    "If an account exists for that email, an OTP has been sent."));
        }
        OtpDetails existing = otpDetailsRepo.findTopByUsersOrderByExpirationTimeDesc(user);
        if (existing != null && existing.getExpirationTime().after(new Timestamp(System.currentTimeMillis()))) {
            return ResponseEntity.ok(Map.of("message",
                    "An OTP was already sent. Please check your inbox."));
        }
        int otp = 100_000 + RANDOM.nextInt(900_000);     // uniform 6-digit
        OtpDetails od = new OtpDetails();
        od.setOtp(otp);
        od.setExpirationTime(new Timestamp(System.currentTimeMillis() + OTP_VALIDITY_MINUTES * 60 * 1000L));
        od.setUsers(user);
        od.setType(PASSWORD_RESET);
        otpDetailsRepo.save(od);

        String subject = "Your OTP for password reset";
        String body = "Hi " + user.getFirstname() + ", your one-time password is: " + otp
                + ". It expires in " + OTP_VALIDITY_MINUTES + " minutes.";
        EmailDetails ed = new EmailDetails();
        ed.setSubject(subject);
        ed.setUser(user);
        ed.setDescription(body);
        emailDetailsRepo.save(ed);
        emailService.sendEmailToUsers(subject, body, email);

        return ResponseEntity.ok(Map.of("message", "OTP sent."));
    }

    @Override
    public ResponseEntity<?> verifyOtp(OtpVerifyRequest request) {
        OtpDetails record = otpDetailsRepo.findByOtpAndEmail(request.otp(), request.email());
        if (record == null) throw new BadRequestException("Invalid OTP.");
        if (record.getExpirationTime().before(new Timestamp(System.currentTimeMillis()))) {
            throw new BadRequestException("OTP expired.");
        }
        return ResponseEntity.ok(Map.of("message", "OTP accepted."));
    }

    @Override
    @Transactional
    public ResponseEntity<?> resetPassword(PasswordResetRequest request) {
        String hash = passwordEncoder.encode(request.newPassword());
        int updated = userRegLoginRepo.updateUserPswrd(hash, request.email());
        if (updated == 0) {
            throw new ResourceNotFoundException("User", request.email());
        }
        return ResponseEntity.ok(Map.of("message", "Password updated successfully."));
    }

    // ============ Logout =================================================
    @Override
    public void invalidateToken(String token) {
        jwtService.logoutUser(token);
    }
}
