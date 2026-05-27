package com.ticks.auth.config;

public final class SecurityRoutes {

    public static final String[] PUBLIC_ENDPOINTS = {
            "/auth/**",
            "/users/check-username",
            "/actuator/health",
            "/actuator/info"
    };

    private SecurityRoutes() {
    }
}
