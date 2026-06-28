package com.ticks.notification.repository;

import com.ticks.notification.entity.NotificationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends MongoRepository<NotificationEntity, UUID> {

    @Query("{ '_id': ?0, 'deleted': false }")
    Optional<NotificationEntity> findActiveById(UUID id);

    Page<NotificationEntity> findByUserIdAndDeletedFalse(UUID userId, Pageable pageable);

    Page<NotificationEntity> findByUserIdAndWorkspaceIdAndDeletedFalse(UUID userId, UUID workspaceId, Pageable pageable);

    @Query(value = "{ 'userId': ?0, 'read': false, 'deleted': false }", count = true)
    long countActiveUnreadByUserId(UUID userId);
}
