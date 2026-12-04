package com.ticks.notification.command.input;

import com.ticks.notification.dto.request.NotificationCreateRequestDto;

import java.util.UUID;

public record CreateNotificationInput(UUID userId, NotificationCreateRequestDto request, String sourceEventId) {

    public CreateNotificationInput(UUID userId, NotificationCreateRequestDto request) {
        this(userId, request, null);
    }
}
