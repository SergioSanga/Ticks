package com.ticks.gateway.config;

import com.ticks.gateway.constants.ApiRoutes;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.util.AntPathMatcher;

import java.util.List;

public final class SecurityRoutes {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();

    private static final List<String> PUBLIC_ENDPOINTS = List.of(
            ApiRoutes.PUBLIC_AUTH,
            ApiRoutes.PUBLIC_USER_CHECK,
            ApiRoutes.PUBLIC_ACTUATOR_HEALTH,
            ApiRoutes.PUBLIC_ACTUATOR_INFO
    );

    private SecurityRoutes() {
    }

    public static boolean isPublic(ServerHttpRequest request) {
        String path = request.getURI().getPath();
        if (PATH_MATCHER.match("/api/v1/auth/mfa/**", path)) {
            return path.equals("/api/v1/auth/mfa/verify");
        }
        return PUBLIC_ENDPOINTS.stream().anyMatch(pattern -> PATH_MATCHER.match(pattern, path));
    }

    public static boolean isWebSocketHandshake(ServerHttpRequest request) {
        return PATH_MATCHER.match(ApiRoutes.WEBSOCKET_HANDSHAKE, request.getURI().getPath());
    }

    public static boolean isNotificationWebSocketHandshake(ServerHttpRequest request) {
        return PATH_MATCHER.match(
                ApiRoutes.NOTIFICATION_WEBSOCKET_HANDSHAKE,
                request.getURI().getPath());
    }
}
