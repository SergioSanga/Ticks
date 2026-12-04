package com.ticks.notification.command.input;

import java.util.UUID;

public record UpdateNotificationPreferenceInput(UUID userId, UUID workspaceId, Boolean notifyOnReplies, Boolean soundEnabled) {
}
