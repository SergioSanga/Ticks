package com.ticks.notification.service;

import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;

import java.util.UUID;

public interface NotificationPreferenceService {

    NotificationPreferenceResponseDto get(UUID userId, UUID workspaceId);

    NotificationPreferenceResponseDto update(UUID userId, UUID workspaceId, Boolean notifyOnReplies, Boolean soundEnabled);

    boolean shouldNotifyOnReplies(UUID userId, UUID workspaceId);
}
