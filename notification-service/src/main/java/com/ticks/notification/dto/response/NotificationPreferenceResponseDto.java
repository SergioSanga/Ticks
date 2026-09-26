package com.ticks.notification.dto.response;

import java.util.UUID;

public record NotificationPreferenceResponseDto(
    UUID workspaceId,
    Boolean notifyOnReplies,
    Boolean soundEnabled
) {
}
