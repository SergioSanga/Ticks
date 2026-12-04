package com.ticks.notification.service.impl;

import com.ticks.notification.dto.response.NotificationPreferenceResponseDto;
import com.ticks.notification.entity.NotificationPreferenceEntity;
import com.ticks.notification.repository.NotificationPreferenceRepository;
import com.ticks.notification.service.NotificationPreferenceService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class NotificationPreferenceServiceImpl implements NotificationPreferenceService {

    private final NotificationPreferenceRepository repository;

    public NotificationPreferenceServiceImpl(NotificationPreferenceRepository repository) {
        this.repository = repository;
    }

    @Override
    public NotificationPreferenceResponseDto get(UUID userId, UUID workspaceId) {
        return repository.findByUserIdAndWorkspaceId(userId, workspaceId)
            .map(preference -> new NotificationPreferenceResponseDto(
                workspaceId,
                enabled(preference.getNotifyOnReplies()),
                enabled(preference.getSoundEnabled())))
            .orElseGet(() -> new NotificationPreferenceResponseDto(workspaceId, true, true));
    }

    @Override
    public NotificationPreferenceResponseDto update(UUID userId, UUID workspaceId, Boolean notifyOnReplies, Boolean soundEnabled) {
        NotificationPreferenceEntity preference = repository.findByUserIdAndWorkspaceId(userId, workspaceId)
            .orElseGet(() -> new NotificationPreferenceEntity(UUID.randomUUID(), userId, workspaceId));
        if (notifyOnReplies != null) {
            preference.setNotifyOnReplies(notifyOnReplies);
        }
        if (soundEnabled != null) {
            preference.setSoundEnabled(soundEnabled);
        }
        boolean replies = enabled(preference.getNotifyOnReplies());
        boolean sound = enabled(preference.getSoundEnabled());
        preference.setNotifyOnReplies(replies);
        preference.setSoundEnabled(sound);
        save(preference, userId, workspaceId, replies, sound);
        return new NotificationPreferenceResponseDto(workspaceId, replies, sound);
    }

    @Override
    public boolean shouldNotifyOnReplies(UUID userId, UUID workspaceId) {
        return repository.findByUserIdAndWorkspaceId(userId, workspaceId)
            .map(NotificationPreferenceEntity::getNotifyOnReplies)
            .map(value -> !Boolean.FALSE.equals(value))
            .orElse(true);
    }

    private void save(NotificationPreferenceEntity preference, UUID userId, UUID workspaceId, boolean notifyOnReplies, boolean soundEnabled) {
        try {
            repository.save(preference);
        } catch (DuplicateKeyException duplicate) {
            repository.findByUserIdAndWorkspaceId(userId, workspaceId).ifPresent(existing -> {
                existing.setNotifyOnReplies(notifyOnReplies);
                existing.setSoundEnabled(soundEnabled);
                repository.save(existing);
            });
        }
    }

    private static boolean enabled(Boolean value) {
        return !Boolean.FALSE.equals(value);
    }
}
