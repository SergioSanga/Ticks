package com.ticks.workspace.event;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record NotificationEvent(
        String eventId,
        String eventType,
        UUID recipientUserId,
        UUID actorUserId,
        UUID workspaceId,
        String notificationType,
        String title,
        String message,
        String linkType,
        UUID linkId,
        UUID conversationId,
        LocalDateTime occurredAt,
        String correlationId,
        String titleKey,
        List<String> titleArgs,
        String messageKey,
        List<String> messageArgs
) {
}
