package com.ticks.workspace.repository;

import com.ticks.workspace.entity.WorkspaceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceRepository extends JpaRepository<WorkspaceEntity, UUID> {

    boolean existsBySlug(String slug);

    boolean existsByInviteCode(String inviteCode);

    boolean existsBySlugAndCreatedBy(String slug, UUID createdBy);

    @Query("""
        SELECT DISTINCT w FROM WorkspaceEntity w
        LEFT JOIN FETCH w.members m
        WHERE w.deleted = false
          AND (
              w.createdBy = :userId
              OR (m.userId = :userId AND m.isActive = true)
          )
        ORDER BY w.createdAt DESC
        """)
    List<WorkspaceEntity> findAllActiveByUser(@Param("userId") UUID userId);

    @Query("""
    SELECT DISTINCT w FROM WorkspaceEntity w
    LEFT JOIN FETCH w.members m
    WHERE w.id = :id
      AND w.deleted = false
    """)
    Optional<WorkspaceEntity> findActiveById(@Param("id") UUID id);
}