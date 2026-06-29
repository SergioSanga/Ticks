package com.ticks.notification.repository;

import com.ticks.notification.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends MongoRepository<NotificationEntity, UUID> {

    Optional<NotificationEntity> findByIdAndDeletedFalse(UUID id);

    Optional<NotificationEntity> findBySourceEventId(String sourceEventId);

    boolean existsBySourceEventId(String sourceEventId);

    Page<NotificationEntity> findByUserIdAndDeletedFalse(UUID userId, Pageable pageable);

    Page<NotificationEntity> findByUserIdAndDeletedFalseAndReadFalse(UUID userId, Pageable pageable);

    Page<NotificationEntity> findByUserIdAndWorkspaceIdAndDeletedFalse(UUID userId, UUID workspaceId, Pageable pageable);

    long countByUserIdAndReadFalseAndDeletedFalse(UUID userId);
}
