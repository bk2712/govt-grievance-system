package com.example.demo.dto.auth;

import com.example.demo.dto.user.UserResponse;

public record LoginResponse(
        String token,
        long expiresInMs,
        UserResponse user
) {}
