package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.mfa")
public record MfaProperties(
        int codeLength,
        int codeExpirationMinutes,
        int maxAttemptsPerChallenge,
        int resendCooldownSeconds
) {
}
