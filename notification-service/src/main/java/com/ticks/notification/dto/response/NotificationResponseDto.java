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

        @Schema(description = "Related entity type")
        LinkTypeEnum linkType,

        @Schema(description = "Related entity ID")
        UUID linkId,

        @Schema(description = "Whether notification has been read")
        Boolean read,

        @Schema(description = "Timestamp when notification was read")
        LocalDateTime readAt,

        @Schema(description = "Creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt
) {}
