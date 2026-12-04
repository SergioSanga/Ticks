package com.ticks.notification.command.input;

import java.util.UUID;

public record GetNotificationPreferenceInput(UUID userId, UUID workspaceId) {
}
