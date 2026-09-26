package com.ticks.workspace.constants;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String API_V1 = "/api/v1";
    public static final String API_INTERNAL = "/api/internal";
    public static final String WORKSPACES = API_V1 + "/workspaces";
    public static final String WORKSPACE_BY_ID = "/{id}";
    public static final String WORKSPACE_INVITE = "/invite/{code}";
    public static final String WORKSPACE_JOIN = "/join/{code}";
    public static final String WORKSPACE_INVITE_CODE = "/{workspaceId}/invite-code";
    public static final String WORKSPACE_MEMBERS = "/{id}/members";
    public static final String WORKSPACE_MEMBERS_SEARCH = "/{id}/members/search";
    public static final String WORKSPACE_MEMBER_BY_ID = "/{id}/members/{userId}";
    public static final String WORKSPACE_MEMBER_ROLE = "/{id}/members/{userId}/role";
    public static final String WORKSPACE_MEMBER_REACTIVATE = "/{id}/members/{userId}/reactivate";
    public static final String INTERNAL_WORKSPACE_MEMBER_ROLE = "/workspaces/{workspaceId}/members/{userId}/role";
    public static final String INTERNAL_WORKSPACE_MEMBER_IDS = "/workspaces/{workspaceId}/member-ids";
    public static final String TASKS = "/{workspaceId}/tasks";
    public static final String TASK_BY_ID = "/{workspaceId}/tasks/{taskId}";
}