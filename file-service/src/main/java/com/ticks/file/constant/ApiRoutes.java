package com.ticks.file.constant;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String BASE = "/api/files";
    public static final String BY_ID = "/{id}";
    public static final String UPLOAD = "/upload";
    public static final String FOLDERS = "/folders";
    public static final String BY_WORKSPACE = "/workspace/{workspaceId}";
    public static final String BY_PARENT = "/parent/{parentId}";
}
