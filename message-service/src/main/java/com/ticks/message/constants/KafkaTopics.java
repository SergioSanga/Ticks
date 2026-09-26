package com.ticks.message.constants;

public final class KafkaTopics {

    private KafkaTopics() {}

    public static final String MESSAGE_EVENTS = "message-events";
    public static final String MESSAGE_MENTIONED = "message.mentioned";
    public static final String DIRECT_MESSAGE_CREATED = "direct-message.created";
    public static final String MESSAGE_REPLY_CREATED = "message-reply.created";
    public static final String MESSAGE_PINNED = "message.pinned";
    public static final String WORKSPACE_EVENTS = "workspace-events";
    public static final String WORKSPACE_MEMBER_JOINED = "workspace.member.joined";
    public static final String WORKSPACE_MEMBER_REMOVED = "workspace.member.removed";
}
