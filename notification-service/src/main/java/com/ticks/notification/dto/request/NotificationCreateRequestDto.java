package com.ticks.notification.dto.request;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(description = "Request to create a notification")
public record NotificationCreateRequestDto(
        @NotNull(message = "{validation.notification.type.required}")
        @Schema(description = "Notification type", example = "MESSAGE")
        NotificationTypeEnum type,

        @NotBlank(message = "{validation.notification.title.required}")
        @Size(min = 1, max = 255, message = "{validation.notification.title.size}")
        @Schema(description = "Notification title", example = "New message")
        String title,

        @Schema(description = "Notification message body", example = "You have a new message in channel general")
        String message,

        @Schema(description = "Related entity type")
        LinkTypeEnum linkType,

        @Schema(description = "Related entity ID")
        UUID linkId,

        @Schema(description = "Workspace ID this notification belongs to")
        UUID workspaceId
) {}
