package com.ticks.gateway.constants;

public final class ApiRoutes {

    private ApiRoutes() {
    }

    public static final String INTERNAL_PREFIX = "/api/internal/";

    public static final String PUBLIC_AUTH = "/api/v1/auth/**";
    public static final String PUBLIC_USER_CHECK = "/api/v1/users/check-username";
    public static final String PUBLIC_ACTUATOR_HEALTH = "/actuator/health";
    public static final String PUBLIC_ACTUATOR_INFO = "/actuator/info";

    public static final String WEBSOCKET_HANDSHAKE = "/ws/**";
    public static final String NOTIFICATION_WEBSOCKET_HANDSHAKE = "/ws/notifications/**";
}
