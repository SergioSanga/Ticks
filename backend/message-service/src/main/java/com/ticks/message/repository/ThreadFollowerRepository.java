package com.ticks.message.repository;

import com.ticks.message.entity.ThreadFollowerEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ThreadFollowerRepository extends JpaRepository<ThreadFollowerEntity, UUID> {

    Optional<ThreadFollowerEntity> findByThreadIdAndUserId(UUID threadId, UUID userId);

    @Query("""
        select follower.userId from ThreadFollowerEntity follower
        where follower.threadId = :threadId
          and (follower.following is null or follower.following = true)
          and follower.userId <> :actorUserId
        """)
    java.util.List<UUID> findActiveFollowerIdsExcluding(
        @Param("threadId") UUID threadId,
        @Param("actorUserId") UUID actorUserId);

    long countByThreadId(UUID threadId);
}
