package com.ticks.message.constants;

public final class ApiRoutes {

    private ApiRoutes() {}

    public static final String API_V1 = "/api/v1";

    public static final String API_INTERNAL = "/api/internal";
    public static final String INTERNAL_MESSAGE_FILES = API_INTERNAL + "/message-files";
    public static final String INTERNAL_MESSAGE_FILE_BY_ITEM = "/{fileItemId}";

    //channels
    public static final String CHANNELS = API_V1 + "/channels";
    public static final String CHANNEL_BY_ID = "/{channelId}";
    public static final String CHANNEL_VISIBILITY = "/{channelId}/visibility";
    public static final String CHANNEL_JOIN = "/{channelId}/join";
    public static final String CHANNEL_LEAVE = "/{channelId}/leave";
    public static final String CHANNEL_MEMBERS = "/{channelId}/members";
    public static final String CHANNEL_MEMBER_ROLE = "/{channelId}/members/{targetUserId}/role";
    public static final String CHANNEL_FAVORITE = "/{channelId}/favorite";

    //unified conversation message pipeline (serves both channel and direct-message conversations)
    public static final String CONVERSATIONS = API_V1 + "/conversations";
    public static final String CONVERSATION_MESSAGES = CONVERSATIONS + "/{conversationId}/messages";
    public static final String DIRECT_CONVERSATIONS = CONVERSATIONS + "/direct";
    public static final String DIRECT_CONVERSATION_OPEN = DIRECT_CONVERSATIONS + "/{targetUserId}";
    public static final String CONVERSATION_PIN = CONVERSATIONS + "/{conversationId}/pin";
    public static final String CONVERSATION_FILES = CONVERSATIONS + "/{conversationId}/files";
    public static final String CONVERSATION_UNREAD = CONVERSATIONS + "/{conversationId}/unread";
    public static final String CONVERSATION_READ = CONVERSATIONS + "/{conversationId}/read";
    public static final String CONVERSATION_UNREAD_SUMMARY = CONVERSATIONS + "/{conversationId}/unread-summary";

    //user blocks (direct-message level)
    public static final String BLOCKS = API_V1 + "/blocks";
    public static final String BLOCK_BY_USER = BLOCKS + "/{blockedUserId}";

    public static final String MESSAGES_SEARCH = "/search";
    // workspace-scoped search across all of the user's member conversations
    public static final String WORKSPACE_MESSAGES_SEARCH = API_V1 + "/messages/search";
    public static final String MESSAGE_BY_ID = "/{messageId}";
    public static final String MESSAGE_PIN = API_V1 + "/messages/{messageId}/pin";
    public static final String CHANNEL_PINS = CHANNELS + "/{channelId}/pins";
    public static final String MESSAGE_REPLIES = "/{messageId}/replies";
    public static final String THREAD_FOLLOW = "/{messageId}/follow";
    public static final String MESSAGE_REACTIONS = "/{messageId}/reactions";
    public static final String MESSAGE_REACTION_BY_EMOJI = "/{messageId}/reactions/{emoji}";

    public static final String PRESENCE = API_V1 + "/status";

    public static final String DEFAULT_CHANNEL_NAME = "general";

    //outbound gateway routes (internal endpoints on other services)
    public static final String FILE_SERVICE_FILES_BATCH = "/api/internal/files/batch";
}
