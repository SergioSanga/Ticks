package com.ticks.auth.repository;

import com.ticks.auth.entity.UserEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByEmailAndDeletedFalse(String email);

    Optional<UserEntity> findByUsername(String username);

    Optional<UserEntity> findByUsernameAndDeletedFalse(String username);

    Optional<UserEntity> findByIdAndDeletedFalse(UUID id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndDeletedFalse(String email);

    boolean existsByUsername(String username);

    boolean existsByUsernameAndDeletedFalse(String username);

    List<UserEntity> findByUsernameIgnoreCase(String username);

    List<UserEntity> findByUsernameIgnoreCaseAndDeletedFalse(String username);
}
