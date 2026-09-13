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
        boolean enabled = shouldNotifyOnReplies(userId, workspaceId);
        return new NotificationPreferenceResponseDto(workspaceId, enabled);
    }

    @Override
    public NotificationPreferenceResponseDto update(UUID userId, UUID workspaceId, boolean notifyOnReplies) {
        NotificationPreferenceEntity preference = repository.findByUserIdAndWorkspaceId(userId, workspaceId)
            .orElseGet(() -> new NotificationPreferenceEntity(UUID.randomUUID(), userId, workspaceId));
        preference.setNotifyOnReplies(notifyOnReplies);
        save(preference, userId, workspaceId, notifyOnReplies);
        return new NotificationPreferenceResponseDto(workspaceId, notifyOnReplies);
    }

    @Override
    public boolean shouldNotifyOnReplies(UUID userId, UUID workspaceId) {
        return repository.findByUserIdAndWorkspaceId(userId, workspaceId)
            .map(NotificationPreferenceEntity::getNotifyOnReplies)
            .map(value -> !Boolean.FALSE.equals(value))
            .orElse(true);
    }

    private void save(NotificationPreferenceEntity preference, UUID userId, UUID workspaceId, boolean enabled) {
        try {
            repository.save(preference);
        } catch (DuplicateKeyException duplicate) {
            repository.findByUserIdAndWorkspaceId(userId, workspaceId).ifPresent(existing -> {
                existing.setNotifyOnReplies(enabled);
                repository.save(existing);
            });
        }
    }
}
