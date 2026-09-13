package com.ticks.notification.repository;

import com.ticks.notification.entity.NotificationPreferenceEntity;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationPreferenceRepository extends MongoRepository<NotificationPreferenceEntity, UUID> {

    Optional<NotificationPreferenceEntity> findByUserIdAndWorkspaceId(UUID userId, UUID workspaceId);
}
