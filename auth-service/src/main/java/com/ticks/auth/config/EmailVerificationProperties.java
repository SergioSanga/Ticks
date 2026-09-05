package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.email-verification")
public record EmailVerificationProperties(
        String frontendUrl,
        long tokenExpirationMinutes,
        long resendCooldownSeconds
) {
}
