package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.lockout")
public record LockoutProperties(
        int maxAttempts,
        int lockDurationMinutes
) {
}
