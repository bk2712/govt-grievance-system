package com.example.demo.service;

import com.example.demo.dto.auth.LoginRequest;
import com.example.demo.dto.auth.LoginResponse;
import com.example.demo.dto.auth.OtpVerifyRequest;
import com.example.demo.dto.auth.PasswordResetRequest;
import com.example.demo.dto.auth.RegisterRequest;
import org.springframework.http.ResponseEntity;

import java.io.IOException;

public interface RegisterLoginService {

    ResponseEntity<?> registerUser(RegisterRequest request) throws IOException;

    ResponseEntity<?> verifyUserForReg(String token);

    ResponseEntity<LoginResponse> loginUser(LoginRequest request);

    ResponseEntity<?> sendOtp(String email);

    ResponseEntity<?> verifyOtp(OtpVerifyRequest request);

    ResponseEntity<?> resetPassword(PasswordResetRequest request);

    void invalidateToken(String token);
}
