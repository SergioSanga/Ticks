package com.ticks.message.repository;

import java.util.UUID;

public interface ConversationUnreadCountView {

    UUID getConversationId();

    long getUnreadCount();
}
