package com.ticks.auth.repository;

import com.ticks.auth.entity.MfaSetting;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface MfaSettingRepository extends JpaRepository<MfaSetting, UUID> {

    Optional<MfaSetting> findByUserId(UUID userId);

    boolean existsByUserIdAndEnabledTrue(UUID userId);
}
