package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Unread messages of a conversation for the current user")
public record ConversationUnreadCountDto(
    @Schema(description = "Conversation identifier")
    UUID conversationId,
    @Schema(description = "Messages from other members not read yet", example = "3")
    long unreadCount
) {}
