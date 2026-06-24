package com.ticks.workspace.repository;

import com.ticks.workspace.entity.WorkspaceMemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

@Repository
public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMemberEntity, UUID> {

    Optional<WorkspaceMemberEntity> findByWorkspaceIdAndUserIdAndIsActiveTrue(UUID workspaceId, UUID userId);
    Optional<WorkspaceMemberEntity> findByWorkspaceIdAndUserId(UUID workspaceId, UUID userId);
    long countByWorkspaceIdAndIsActiveTrue(UUID workspaceId);

    @Query("SELECT m FROM WorkspaceMemberEntity m JOIN FETCH m.role WHERE m.workspace.id = :workspaceId AND m.isActive = true ORDER BY m.createdAt ASC")
    List<WorkspaceMemberEntity> findActiveMembersByWorkspaceId(@Param("workspaceId") UUID workspaceId);
}
