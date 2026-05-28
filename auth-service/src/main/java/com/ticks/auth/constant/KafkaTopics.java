package com.ticks.auth.constant;

public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String USER_EVENTS = "user-events";
    public static final String USER_REGISTERED = "user.registered";
    public static final String USER_DELETED = "user.deleted";
    public static final String USER_UPDATED = "user.updated";
}
