package com.ticks.auth.config;

public final class SecurityRoutes {

    public static final String[] PUBLIC_ENDPOINTS = {
            "/auth/login",
            "/auth/register",
            "/auth/refresh",
            "/auth/logout",
            "/auth/mfa/send-code",
            "/auth/mfa/verify",
            "/users",
            "/users/**",
            "/actuator/health",
            "/actuator/info"
    };

    private SecurityRoutes() {
    }
}
