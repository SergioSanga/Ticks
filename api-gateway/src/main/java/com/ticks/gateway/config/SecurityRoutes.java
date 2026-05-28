package com.ticks.gateway.config;

import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.AntPathMatcher;

import java.util.List;

public final class SecurityRoutes {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private static final List<String> PUBLIC_ENDPOINTS = List.of(
            "/api/auth/**",
            "/api/users/check-username",
            "/actuator/health",
            "/actuator/info"
    );

    private SecurityRoutes() {
    }

    public static boolean isPublic(ServerHttpRequest request) {
        String path = request.getURI().getPath();
        return PUBLIC_ENDPOINTS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }
}
