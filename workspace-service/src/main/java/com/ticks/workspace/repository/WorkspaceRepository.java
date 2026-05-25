package com.ticks.workspace.repository;

import com.ticks.workspace.entity.Workspace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceRepository extends JpaRepository<Workspace, UUID> {

    boolean existsBySlug(String slug);
    boolean existsByInviteCode(String inviteCode);
    boolean existsBySlugAndCreatedBy(String slug, UUID createdBy);

    @Query("""
        SELECT DISTINCT w FROM Workspace w
        LEFT JOIN w.members m
        WHERE w.deletedAt IS NULL
          AND (
              w.createdBy = :userId
              OR (m.userId = :userId AND m.isActive = true)
          )
        ORDER BY w.createdAt DESC
        """)
    List<Workspace> findAllActiveByUser(@Param("userId") UUID userId);

    @Query("""
        SELECT w FROM Workspace w
        WHERE w.id = :id AND w.deletedAt IS NULL
        """)
    Optional<Workspace> findActiveById(@Param("id") UUID id);
}