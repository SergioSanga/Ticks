package com.ticks.auth.repository;

import com.ticks.auth.entity.LoginAttemptEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttemptEntity, UUID> {

    int countByIpAddressAndCreatedAtAfter(String ipAddress, LocalDateTime after);

    int deleteByCreatedAtBefore(LocalDateTime before);
}
