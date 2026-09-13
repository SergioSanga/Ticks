package com.ticks.notification.dto.response;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Notification response")
public record NotificationResponseDto(
        @Schema(description = "Notification ID")
        UUID id,

        @Schema(description = "User ID this notification belongs to")
        UUID userId,

        @Schema(description = "Workspace ID")
        UUID workspaceId,

        @Schema(description = "Notification type")
        NotificationTypeEnum type,

        @Schema(description = "Notification title")
        String title,

        @Schema(description = "Notification message body")
        String message,

        @Schema(description = "Message key used to localize the title at read time", nullable = true)
        String titleKey,

        @Schema(description = "Related entity type")
        LinkTypeEnum linkType,

        @Schema(description = "Related entity ID")
        UUID linkId,

        @Schema(description = "ID of the user who triggered the notification", nullable = true)
        UUID actorUserId,

        @Schema(description = "Conversation (channel or DM) ID this notification links to", nullable = true)
        UUID conversationId,

        @Schema(description = "Whether notification has been read")
        Boolean read,

        @Schema(description = "Timestamp when notification was read")
        LocalDateTime readAt,

        @Schema(description = "Creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt,

        UUID threadId,
        UUID replyId,
        String threadPreview,
        String replyPreview,
        String conversationName
) {

    public NotificationResponseDto(
            UUID id,
            UUID userId,
            UUID workspaceId,
            NotificationTypeEnum type,
            String title,
            String message,
            LinkTypeEnum linkType,
            UUID linkId,
            Boolean read,
            LocalDateTime readAt,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this(id, userId, workspaceId, type, title, message, null, linkType, linkId, null,
            null, read, readAt, createdAt, updatedAt, null, null, null, null, null);
    }

    public NotificationResponseDto(
            UUID id, UUID userId, UUID workspaceId, NotificationTypeEnum type,
            String title, String message, String titleKey, LinkTypeEnum linkType,
            UUID linkId, UUID actorUserId, UUID conversationId, Boolean read,
            LocalDateTime readAt, LocalDateTime createdAt, LocalDateTime updatedAt
    ) {
        this(id, userId, workspaceId, type, title, message, titleKey, linkType, linkId,
            actorUserId, conversationId, read, readAt, createdAt, updatedAt,
            null, null, null, null, null);
    }
}
