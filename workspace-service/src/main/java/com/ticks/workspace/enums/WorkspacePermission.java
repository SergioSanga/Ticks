package com.ticks.workspace.enums;

import java.util.Set;

public enum WorkspacePermission {

    WORKSPACE_CREATE("workspace:create", "workspace", "Create workspaces"),
    WORKSPACE_READ("workspace:read", "workspace", "Read workspace details"),
    WORKSPACE_UPDATE("workspace:update", "workspace", "Update workspace settings"),
    WORKSPACE_DELETE("workspace:delete", "workspace", "Delete workspace"),

    MEMBER_READ("member:read", "member", "View workspace members"),
    MEMBER_INVITE("member:invite", "member", "Invite workspace members"),
    MEMBER_UPDATE("member:update", "member", "Update workspace members"),
    MEMBER_REMOVE("member:remove", "member", "Remove workspace members"),

    CHANNEL_READ("channel:read", "channel", "View channels"),
    CHANNEL_CREATE("channel:create", "channel", "Create channels"),
    CHANNEL_UPDATE("channel:update", "channel", "Update channels"),
    CHANNEL_DELETE("channel:delete", "channel", "Delete channels"),

    MESSAGE_READ("message:read", "message", "View messages"),
    MESSAGE_CREATE("message:create", "message", "Create messages"),
    MESSAGE_UPDATE("message:update", "message", "Update messages"),
    MESSAGE_DELETE("message:delete", "message", "Delete messages"),
    MESSAGE_PIN("message:pin", "message", "Pin messages"),

    TASK_READ("task:read", "task", "View tasks"),
    TASK_CREATE("task:create", "task", "Create tasks"),
    TASK_UPDATE("task:update", "task", "Update tasks"),
    TASK_DELETE("task:delete", "task", "Delete tasks"),

    CALENDAR_READ("calendar:read", "calendar", "View calendar events"),
    CALENDAR_CREATE("calendar:create", "calendar", "Create calendar events"),
    CALENDAR_UPDATE("calendar:update", "calendar", "Update calendar events"),
    CALENDAR_DELETE("calendar:delete", "calendar", "Delete calendar events"),

    NOTIFICATION_READ("notification:read", "notification", "Read notifications"),
    NOTIFICATION_UPDATE("notification:update", "notification", "Update notification preferences");

    private static final Set<WorkspacePermission> GUEST_PERMISSIONS = Set.of(
            WORKSPACE_READ,
            MEMBER_READ,
            CHANNEL_READ,
            MESSAGE_READ,
            TASK_READ,
            CALENDAR_READ,
            NOTIFICATION_READ
    );

    private static final Set<WorkspacePermission> MEMBER_PERMISSIONS = Set.of(
            WORKSPACE_CREATE,
            WORKSPACE_READ,
            MEMBER_READ,
            CHANNEL_READ,
            CHANNEL_CREATE,
            MESSAGE_READ,
            MESSAGE_CREATE,
            MESSAGE_UPDATE,
            TASK_READ,
            TASK_CREATE,
            TASK_UPDATE,
            CALENDAR_READ,
            CALENDAR_CREATE,
            CALENDAR_UPDATE,
            NOTIFICATION_READ,
            NOTIFICATION_UPDATE
    );

    private static final Set<WorkspacePermission> ADMIN_PERMISSIONS = Set.of(
            WORKSPACE_CREATE,
            WORKSPACE_READ,
            WORKSPACE_UPDATE,
            MEMBER_READ,
            MEMBER_INVITE,
            MEMBER_UPDATE,
            MEMBER_REMOVE,
            CHANNEL_READ,
            CHANNEL_CREATE,
            CHANNEL_UPDATE,
            CHANNEL_DELETE,
            MESSAGE_READ,
            MESSAGE_CREATE,
            MESSAGE_UPDATE,
            MESSAGE_DELETE,
            MESSAGE_PIN,
            TASK_READ,
            TASK_CREATE,
            TASK_UPDATE,
            TASK_DELETE,
            CALENDAR_READ,
            CALENDAR_CREATE,
            CALENDAR_UPDATE,
            CALENDAR_DELETE,
            NOTIFICATION_READ,
            NOTIFICATION_UPDATE
    );

    private final String value;
    private final String category;
    private final String description;

    WorkspacePermission(String value, String category, String description) {
        this.value = value;
        this.category = category;
        this.description = description;
    }

    public String getValue() {
        return value;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public static Set<WorkspacePermission> defaultsFor(WorkspaceRole role) {
        return switch (role) {
            case OWNER -> Set.of(values());
            case ADMIN -> ADMIN_PERMISSIONS;
            case MEMBER -> MEMBER_PERMISSIONS;
            case GUEST -> GUEST_PERMISSIONS;
        };
    }
}
