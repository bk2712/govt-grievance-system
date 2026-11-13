package com.example.demo.config.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Binds to {@code app.jwt.*} and is injected wherever JWT signing config is required.
 * Replaces the former hardcoded SECRET_KEY in {@code JwtServiceImpl}.
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank String secret,
        @Positive long expirationMs,
        @NotBlank String issuer
) {}
