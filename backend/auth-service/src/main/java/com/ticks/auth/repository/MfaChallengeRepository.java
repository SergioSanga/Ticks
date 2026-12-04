package com.ticks.auth.repository;

import com.ticks.auth.entity.MfaChallengeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MfaChallengeRepository extends JpaRepository<MfaChallengeEntity, UUID> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<MfaChallengeEntity> findByChallengeToken(String challengeToken);

    Optional<MfaChallengeEntity> findFirstByUserIdOrderByCreatedAtDesc(UUID userId);

    List<MfaChallengeEntity> findByUserIdAndVerifiedFalse(UUID userId);
}
