package com.ticks.notification.constants;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String API_V1 = "/api/v1";
    public static final String NOTIFICATIONS = API_V1 + "/notifications";
    public static final String NOTIFICATIONS_GATEWAY = "/api/notifications";
    public static final String NOTIFICATION_BY_ID = "/{id}";
    public static final String NOTIFICATION_MARK_READ = "/{id}/read";
    public static final String NOTIFICATION_MARK_ALL_READ = "/read-all";
    public static final String NOTIFICATION_UNREAD_COUNT = "/unread-count";
    public static final String NOTIFICATION_PREFERENCES = "/preferences/{workspaceId}";
}
