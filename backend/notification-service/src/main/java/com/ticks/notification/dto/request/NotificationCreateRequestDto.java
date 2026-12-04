package com.ticks.notification.dto.request;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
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

        @Schema(description = "Message key used to localize the title at read time", nullable = true)
        String titleKey,

        @Schema(description = "Arguments to interpolate into the localized title", nullable = true)
        List<String> titleArgs,

        @Schema(description = "Message key used to localize the body at read time", nullable = true)
        String messageKey,

        @Schema(description = "Arguments to interpolate into the localized body", nullable = true)
        List<String> messageArgs,

        @Schema(description = "Related entity type")
        LinkTypeEnum linkType,

        @Schema(description = "Related entity ID")
        UUID linkId,

        @Schema(description = "Workspace ID this notification belongs to")
        UUID workspaceId,

        @Schema(description = "ID of the user who triggered the notification", nullable = true)
        UUID actorUserId,

        @Schema(description = "Conversation (channel or DM) ID this notification links to", nullable = true)
        UUID conversationId,

        UUID threadId,
        UUID replyId,
        String threadPreview,
        String replyPreview,
        String conversationName
) {

    public NotificationCreateRequestDto(
            NotificationTypeEnum type,
            String title,
            String message,
            LinkTypeEnum linkType,
            UUID linkId,
            UUID workspaceId
    ) {
        this(type, title, message, null, null, null, null, linkType, linkId, workspaceId,
            null, null, null, null, null, null, null);
    }

    public NotificationCreateRequestDto(
            NotificationTypeEnum type, String title, String message, String titleKey,
            List<String> titleArgs, String messageKey, List<String> messageArgs,
            LinkTypeEnum linkType, UUID linkId, UUID workspaceId, UUID actorUserId,
            UUID conversationId
    ) {
        this(type, title, message, titleKey, titleArgs, messageKey, messageArgs, linkType,
            linkId, workspaceId, actorUserId, conversationId, null, null, null, null, null);
    }
}
