package com.ticks.message.websocket.constants;

public final class ApiRoutes {

    private ApiRoutes() {}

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

    // --- Status ---
    public static final String APP_STATUS = APP_PREFIX + "/status";

    // --- Presence topics ---
    public static final String TOPIC_PRESENCE = TOPIC_DEST + "/presence";

    // --- Channel topics ---
    public static final String TOPIC_CHANNELS = TOPIC_DEST + "/channels/";

    // --- Direct message queues ---
    public static final String QUEUE_DM = QUEUE_DEST + "/dm";
}
