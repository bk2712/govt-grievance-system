package com.example.demo.dto.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ShareOtpRequest(
        @NotBlank @Email String email
) {}
