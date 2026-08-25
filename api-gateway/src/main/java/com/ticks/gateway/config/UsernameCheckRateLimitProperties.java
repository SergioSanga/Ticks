package com.ticks.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.rate-limit.username-check")
public record UsernameCheckRateLimitProperties(int maxRequestsPerMinute, int windowSeconds) {

    public UsernameCheckRateLimitProperties {
        if (maxRequestsPerMinute <= 0) {
            throw new IllegalArgumentException("maxRequestsPerMinute must be greater than 0");
        }
        if (windowSeconds <= 0) {
            throw new IllegalArgumentException("windowSeconds must be greater than 0");
        }
    }
}
