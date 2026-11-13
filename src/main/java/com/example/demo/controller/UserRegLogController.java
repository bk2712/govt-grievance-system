package com.example.demo.controller;

import com.example.demo.dto.auth.LoginRequest;
import com.example.demo.dto.auth.LoginResponse;
import com.example.demo.dto.auth.OtpVerifyRequest;
import com.example.demo.dto.auth.PasswordResetRequest;
import com.example.demo.dto.auth.RegisterRequest;
import com.example.demo.dto.auth.ShareOtpRequest;
import com.example.demo.service.RegisterLoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/user")
@Tag(name = "auth", description = "Registration, login, OTP, password reset, email verification")
public class UserRegLogController {

    private final RegisterLoginService regLogService;

    public UserRegLogController(RegisterLoginService regLogService) {
        this.regLogService = regLogService;
    }

    @Operation(summary = "Register a new citizen account (sends verification email)")
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) throws IOException {
        return regLogService.registerUser(request);
    }

    @Operation(summary = "Login with email + password, returns JWT")
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return regLogService.loginUser(request);
    }

    @Operation(summary = "Send a 6-digit OTP to the given email for password reset")
    @PostMapping("/share-otp")
    public ResponseEntity<?> shareOtp(@Valid @RequestBody ShareOtpRequest request) {
        return regLogService.sendOtp(request.email());
    }

    @Operation(summary = "Verify an OTP that was previously sent")
    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return regLogService.verifyOtp(request);
    }

    @Operation(summary = "Set a new password after verifying OTP")
    @PostMapping("/set-new-password")
    public ResponseEntity<?> setNewPassword(@Valid @RequestBody PasswordResetRequest request) {
        return regLogService.resetPassword(request);
    }

    @Operation(summary = "Verify a user's email via one-shot token in the verification link")
    @GetMapping("/verify-email")
    public ResponseEntity<?> verifyEmail(@RequestParam String token) {
        return regLogService.verifyUserForReg(token);
    }

    @Operation(summary = "Invalidate the caller's JWT (Redis-backed blacklist with TTL)")
    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            regLogService.invalidateToken(header.substring(7));
        }
        return ResponseEntity.ok(Map.of("message", "Logged out successfully."));
    }
}
