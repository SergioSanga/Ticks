package com.ticks.notification.constants;

public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String USER_EVENTS = "user-events";
    public static final String MESSAGE_EVENTS = "message-events";
    public static final String WORKSPACE_EVENTS = "workspace-events";

    public static final String USER_EVENTS_DLQ = "user-events.DLQ";
    public static final String MESSAGE_EVENTS_DLQ = "message-events.DLQ";
    public static final String WORKSPACE_EVENTS_DLQ = "workspace-events.DLQ";

    public static final String DLQ_SUFFIX = ".DLQ";

    public static String getDlqTopic(String originalTopic) {
        return originalTopic + DLQ_SUFFIX;
    }
}
