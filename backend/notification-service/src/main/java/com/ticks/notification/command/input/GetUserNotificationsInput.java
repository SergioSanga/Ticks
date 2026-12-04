package com.ticks.notification.command.input;

import org.springframework.data.domain.Pageable;

import java.util.UUID;

public record GetUserNotificationsInput(UUID userId, Pageable pageable, Boolean unread) {

    public GetUserNotificationsInput(UUID userId, Pageable pageable) {
        this(userId, pageable, null);
    }
}
