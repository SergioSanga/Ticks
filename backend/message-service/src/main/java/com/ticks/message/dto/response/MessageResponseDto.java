package com.ticks.message.dto.response;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.constants.MessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record MessageResponseDto(
    @Schema(description = "Message ID")
    UUID id,

    @Schema(description = "Conversation ID (channel or direct-message conversation)")
    UUID conversationId,

    @Schema(description = "Workspace ID")
    UUID workspaceId,

    @Schema(description = "Sender user ID")
    UUID userId,

    @Schema(description = "Parent message ID (for replies)")
    UUID parentId,

    @Schema(description = "Message content")
    String content,

    @Schema(description = "Message type", example = "TEXT")
    MessageTypeEnum messageType,

    @Schema(description = "Whether the message has been edited")
    Boolean edited,

    @Schema(description = "Whether the message is pinned")
    Boolean pinned,

    @Schema(description = "Whether the message content has been deleted")
    Boolean contentDeleted,

    @Schema(description = "Creation timestamp")
    LocalDateTime createdAt,

    @Schema(description = "Last update timestamp")
    LocalDateTime updatedAt,

    @Schema(description = "Number of replies in this message's thread")
    Long replyCount,

    @Schema(description = "Files attached to this message")
    List<MessageFileResponseDto> files,

    @Schema(description = "Type of conversation this message belongs to")
    ConversationTypeEnum conversationType,

    @Schema(description = "Reactions aggregated by emoji")
    List<ReactionAggregateDto> reactions
) {
    public MessageResponseDto(
        UUID id,
        UUID conversationId,
        UUID workspaceId,
        UUID userId,
        UUID parentId,
        String content,
        MessageTypeEnum messageType,
        Boolean edited,
        Boolean pinned,
        Boolean contentDeleted,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long replyCount,
        List<MessageFileResponseDto> files,
        ConversationTypeEnum conversationType
    ) {
        this(id, conversationId, workspaceId, userId, parentId, content, messageType, edited, pinned, contentDeleted, createdAt, updatedAt, replyCount, files, conversationType, List.of());
    }
}
