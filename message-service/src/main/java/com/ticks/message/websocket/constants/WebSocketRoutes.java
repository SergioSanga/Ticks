package com.ticks.message.websocket.constants;

public final class WebSocketRoutes {

    private WebSocketRoutes() {}

    // --- Broker ---
    public static final String APP_PREFIX = "/app";
    public static final String TOPIC_DEST = "/topic";
    public static final String QUEUE_DEST = "/queue";
    public static final String USER_PREFIX = "/user";

    // --- Endpoints ---
    public static final String WS = "/ws";
    public static final String WS_MESSAGES = WS + "/messages";
    public static final String WS_TEST = WS + "/test";

    // --- Reply destinations ---
    public static final String WS_ERRORS = QUEUE_DEST + "/errors";
    public static final String WS_TEST_REPLY = QUEUE_DEST + WS_TEST;

    // --- Status (client sends to APP_PREFIX + this path; Spring strips APP_PREFIX before @MessageMapping matching) ---
    public static final String STATUS = "/status";

    // --- Typing (client sends to APP_PREFIX + this path; Spring strips APP_PREFIX before @MessageMapping matching) ---
    public static final String TYPING_START = "/channels/{channelId}/typing/start";
    public static final String TYPING_STOP = "/channels/{channelId}/typing/stop";

    // --- Presence topics ---
    public static final String TOPIC_PRESENCE = TOPIC_DEST + "/presence";

    // --- Unified conversation topics (channel and direct-message conversations) ---
    public static final String TOPIC_CONVERSATIONS = TOPIC_DEST + "/conversations/";

    // --- Workspace-wide topics (channel lifecycle: clients subscribe on workspace entry) ---
    public static final String TOPIC_WORKSPACES = TOPIC_DEST + "/workspaces/";
}
