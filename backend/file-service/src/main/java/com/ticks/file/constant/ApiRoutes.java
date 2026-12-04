package com.ticks.file.constant;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String BASE = "/api/files";
    public static final String BY_ID = "/{id}";
    public static final String CONTENT = "/{id}/content";
    public static final String DOWNLOAD = "/{id}/download";
    public static final String DOWNLOAD_URL = "/{id}/download-url";
    public static final String UPLOAD = "/upload";
    public static final String FOLDERS = "/folders";
    public static final String BY_WORKSPACE = "/workspace/{workspaceId}";
    public static final String BY_PARENT = "/parent/{parentId}";

    public static final String API_INTERNAL = "/api/internal";
    public static final String FILES = "/files";
    public static final String FILES_BATCH = "/batch";

    public static final String MESSAGE_SERVICE_MESSAGE_FILE_BY_ITEM = "/api/internal/message-files/{fileItemId}";
}
