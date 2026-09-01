package com.ticks.message.repository;

import com.ticks.message.entity.ThreadFollowerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ThreadFollowerRepository extends JpaRepository<ThreadFollowerEntity, UUID> {

    boolean existsByThreadIdAndUserId(UUID threadId, UUID userId);

    Optional<ThreadFollowerEntity> findByThreadIdAndUserId(UUID threadId, UUID userId);

    @Transactional
    void deleteByThreadIdAndUserId(UUID threadId, UUID userId);

    long countByThreadId(UUID threadId);
}
