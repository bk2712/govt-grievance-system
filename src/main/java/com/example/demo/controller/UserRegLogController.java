package com.example.demo.controller;

import com.example.demo.entity.OtpDetails;
import com.example.demo.entity.Users;
import com.example.demo.service.JwtServiceImpl;
import com.example.demo.service.RegisterLoginService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("api/v1/user")
public class UserRegLogController {

    @Autowired
    RegisterLoginService regLogService;

    private static final Logger LOG = LoggerFactory.getLogger(UserRegLogController.class);

    @PostMapping("/register")
    public ResponseEntity<?> userReg(@RequestBody Users users) throws IOException {
        return regLogService.registerUser(users);
    }

    @PostMapping("/login")
    public ResponseEntity<?> userLogin(@RequestBody Users users){
        LOG.info("Login api called");
        return regLogService.loginUser(users);
    }

    @PostMapping("/share-otp")
    public ResponseEntity<?> sendOtp(@RequestParam String email){
        LOG.info("Email shared: {}", email);
        return regLogService.sendOtp(email);
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> sendOtp(@RequestParam String email, @RequestBody OtpDetails otpDetails){
        return regLogService.verifyOtp(email, otpDetails);
    }

    @PostMapping("/set-new-password")
    public ResponseEntity<?> setNewPassword(@RequestParam String email, @RequestBody Users users){
        return regLogService.resetPassword(email, users);
    }


    @GetMapping("/verify-email")
    public ResponseEntity<?> verifyUserForReg(@RequestParam String token){
        return regLogService.verifyUserForReg(token);
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            regLogService.invalidateToken(token);
        }
        return ResponseEntity.ok("Logged out successfully.");
    }
}
