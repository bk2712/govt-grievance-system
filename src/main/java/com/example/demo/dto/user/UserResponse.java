package com.example.demo.dto.user;

import com.example.demo.entity.enums.Role;

import java.sql.Timestamp;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String firstname,
        String lastname,
        String phone,
        String city,
        String state,
        Role role,
        boolean enabled,
        Timestamp createdAt
) {}
