package com.ticks.message.constants;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String API_V1 = "/api/v1";

    //chanels
    public static final String CHANNELS = API_V1 + "/channels";
    public static final String CHANNEL_BY_ID = "/{channelId}";
    public static final String CHANNEL_VISIBILITY = "/{channelId}/visibility";
    public static final String CHANNEL_JOIN = "/{channelId}/join";
    public static final String CHANNEL_LEAVE = "/{channelId}/leave";
    public static final String CHANNEL_MEMBERS = "/{channelId}/members";
    public static final String CHANNEL_MEMBER_ROLE = "/{channelId}/members/{targetUserId}/role";
    public static final String CHANNEL_FAVORITE = "/{channelId}/favorite";
    public static final String CHANNEL_MESSAGES = CHANNELS + "/{channelId}/messages";
    
    //direct messages
    public static final String DIRECT_MESSAGES = API_V1 + "/direct-messages/workspaces/{workspaceId}";
    public static final String DM_OPEN = API_V1 + "/direct-messages/workspaces/{workspaceId}/open/{targetUserId}";
    public static final String DM_MESSAGES = API_V1 + "/direct-messages/{dmId}/messages";
    public static final String DM_MESSAGE_BY_ID = DM_MESSAGES + "/{messageId}";

    public static final String MESSAGES_SEARCH = "/search";
    public static final String MESSAGE_BY_ID = "/{messageId}";
    public static final String MESSAGE_REPLIES = "/{messageId}/replies";

    public static final String PRESENCE = API_V1 + "/status";

    public static final String DEFAULT_CHANNEL_NAME = "general";
}
