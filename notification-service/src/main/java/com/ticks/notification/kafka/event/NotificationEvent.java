package com.ticks.notification.kafka.event;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record NotificationEvent(
        String eventId,
        String eventType,
        UUID recipientUserId,
        UUID actorUserId,
        UUID workspaceId,
        NotificationTypeEnum notificationType,
        String title,
        String message,
        LinkTypeEnum linkType,
        UUID linkId,
        UUID conversationId,
        LocalDateTime occurredAt,
        String correlationId,
        String titleKey,
        List<String> titleArgs,
        String messageKey,
        List<String> messageArgs,
        UUID threadId,
        UUID replyId,
        String threadPreview,
        String replyPreview,
        String conversationName
) {
    public NotificationEvent(
            String eventId, String eventType, UUID recipientUserId, UUID actorUserId,
            UUID workspaceId, NotificationTypeEnum notificationType, String title, String message,
            LinkTypeEnum linkType, UUID linkId, UUID conversationId, LocalDateTime occurredAt,
            String correlationId, String titleKey, List<String> titleArgs,
            String messageKey, List<String> messageArgs
    ) {
        this(eventId, eventType, recipientUserId, actorUserId, workspaceId, notificationType,
            title, message, linkType, linkId, conversationId, occurredAt, correlationId,
            titleKey, titleArgs, messageKey, messageArgs, null, null, null, null, null);
    }
}
