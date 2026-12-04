package com.ticks.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.rate-limit")
public record RateLimitProperties(
        int maxAttempts,
        int windowMinutes
) {
}
