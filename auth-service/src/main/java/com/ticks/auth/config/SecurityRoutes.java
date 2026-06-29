package com.ticks.auth.config;

public final class SecurityRoutes {

    public static final String[] PUBLIC_ENDPOINTS = {
            "/auth/**",
            "/users/check-username",
            "/actuator/health",
            "/actuator/info",
            "/api-docs",
            "/api-docs/**",
            "/v3/api-docs/**",
            "/swagger-ui.html",
            "/swagger-ui/**"
    };

    private SecurityRoutes() {
    }
}
