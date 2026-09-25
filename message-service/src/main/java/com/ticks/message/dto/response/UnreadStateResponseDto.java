package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Unread state of a conversation for the current user")
public record UnreadStateResponseDto(
        @Schema(description = "Conversation identifier", example = "3250eb2f-a5f2-405c-ba6d-1e9fd7c8e4ca")
        UUID conversationId,
        @Schema(description = "Number of unread messages", example = "12")
        int unreadCount,
        @Schema(description = "Id of the oldest unread message, null when there are none")
        UUID firstUnreadMessageId) {
}
