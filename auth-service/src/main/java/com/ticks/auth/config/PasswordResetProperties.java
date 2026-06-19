package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.password-reset")
public record PasswordResetProperties(
        int codeLength,
        int codeExpirationMinutes,
        int maxAttempts
) {
}
