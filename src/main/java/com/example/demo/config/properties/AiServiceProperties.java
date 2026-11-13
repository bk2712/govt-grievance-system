package com.example.demo.config.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Binds the external AI microservice location, shared-secret, timeout, and feature toggle.
 * When {@code enabled=false} the AI client short-circuits and grievances are saved without AI suggestions.
 */
@Validated
@ConfigurationProperties(prefix = "app.ai")
public record AiServiceProperties(
        @NotBlank String baseUrl,
        @NotBlank String apiToken,
        @Positive int timeoutMs,
        boolean enabled
) {}
