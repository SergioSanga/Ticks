package com.ticks.notification.kafka.event;

import com.ticks.notification.constants.LinkTypeEnum;
import com.ticks.notification.constants.NotificationTypeEnum;

import java.time.LocalDateTime;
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
        String correlationId
) {
}
