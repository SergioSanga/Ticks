package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "AI summary of the unread messages of a conversation")
public record UnreadSummaryResponseDto(
        @Schema(description = "Conversation identifier", example = "3250eb2f-a5f2-405c-ba6d-1e9fd7c8e4ca")
        UUID conversationId,
        @Schema(description = "Total unread messages at request time", example = "12")
        int unreadCount,
        @Schema(description = "Number of messages sent to the AI model", example = "12")
        int summarizedCount,
        @Schema(description = "Id of the oldest unread message")
        UUID firstUnreadMessageId,
        @Schema(description = "AI-generated summary")
        String summary) {
}
