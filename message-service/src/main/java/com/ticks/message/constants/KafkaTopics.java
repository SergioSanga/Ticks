package com.ticks.message.constants;

public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String MESSAGE_EVENTS = "message-events";
    public static final String MESSAGE_CREATED = "message.created";
    public static final String MESSAGE_MENTIONED = "message.mentioned";
    public static final String DIRECT_MESSAGE_CREATED = "direct-message.created";
    public static final String MESSAGE_REACTION_CREATED = "message-reaction.created";
    public static final String MESSAGE_REPLY_CREATED = "message-reply.created";
}
