package com.ticks.notification.constants;

public final class SecurityConstants {

    private SecurityConstants() {}

    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USER_ROLE_HEADER = "X-User-Role";
    public static final String USER_PERMISSIONS_HEADER = "X-User-Permissions";
    public static final String WORKSPACE_ID_HEADER = "X-Workspace-Id";
    public static final String WORKSPACE_ROLE_HEADER = "X-Workspace-Role";
    public static final String ROLE_AUTHORITY_PREFIX = "ROLE_";
    public static final String PERMISSION_AUTHORITY_PREFIX = "PERMISSION_";
    public static final String NOTIFICATIONS_WEBSOCKET_ENDPOINT = "/ws/notifications";
    public static final String QUEUE_DESTINATION_PREFIX = "/queue";
    public static final String USER_DESTINATION_PREFIX = "/user";
    public static final String NOTIFICATIONS_DESTINATION = "/queue/notifications";
    public static final String USER_NOTIFICATIONS_DESTINATION = "/user/queue/notifications";
}
