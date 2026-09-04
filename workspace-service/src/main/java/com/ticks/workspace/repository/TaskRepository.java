package com.ticks.workspace.repository;

import com.ticks.workspace.entity.TaskEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<TaskEntity, UUID> {

    Optional<TaskEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    List<TaskEntity> findByWorkspaceId(UUID workspaceId);

    @Query("""
        SELECT DISTINCT t FROM TaskEntity t LEFT JOIN t.assignees a
        WHERE t.workspace.id = :workspaceId
          AND (t.createdBy = :userId OR a.userId = :userId)
        """)
    List<TaskEntity> findParticipatingByWorkspaceId(@Param("workspaceId") UUID workspaceId, @Param("userId") UUID userId);

    List<TaskEntity> findByMessageId(UUID messageId);

    boolean existsByWorkspaceIdAndCode(UUID workspaceId, String code);
}
