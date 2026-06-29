package com.ticks.notification.command.input;

import java.util.UUID;

public record DeleteNotificationInput(UUID id, UUID userId) {
}
