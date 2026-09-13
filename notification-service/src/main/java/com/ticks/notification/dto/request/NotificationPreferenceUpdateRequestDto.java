package com.ticks.notification.dto.request;

import jakarta.validation.constraints.NotNull;

public record NotificationPreferenceUpdateRequestDto(
    @NotNull Boolean notifyOnReplies
) {
}
