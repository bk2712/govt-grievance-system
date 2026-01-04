package com.example.demo.service;

import com.example.demo.entity.OtpDetails;
import com.example.demo.entity.Users;
import org.springframework.http.ResponseEntity;

import java.io.IOException;

public interface RegisterLoginService {

    // <---------------Below two are the part of registration process---------------->
    public ResponseEntity<?> registerUser(Users users) throws IOException;

    ResponseEntity<?> verifyUserForReg(String token);


//    <-------------Below method is used for login---------------------->
    public ResponseEntity<?> loginUser(Users users);


//    <--------------Below methods are the part of forget/ reset password------------>
    public ResponseEntity<?> sendOtp(String email);

    public ResponseEntity<?> verifyOtp(String email, OtpDetails otp);

    ResponseEntity<?> resetPassword(String email, Users users);


//    <--------------Below method will be used to logout user----------------------->
    void invalidateToken(String token);
}
