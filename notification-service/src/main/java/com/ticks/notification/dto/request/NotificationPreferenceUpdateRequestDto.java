package com.ticks.notification.dto.request;

public record NotificationPreferenceUpdateRequestDto(
    Boolean notifyOnReplies,
    Boolean soundEnabled
) {
}
