package com.ticks.message.repository;

import com.ticks.message.constants.ConversationTypeEnum;
import com.ticks.message.entity.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ConversationRepository extends JpaRepository<ConversationEntity, UUID> {

    Optional<ConversationEntity> findFirstByWorkspaceIdAndTypeAndNameIgnoreCaseAndDeletedFalse(
            UUID workspaceId, ConversationTypeEnum type, String name);

    boolean existsByWorkspaceIdAndTypeAndNameAndDeletedFalse(UUID workspaceId, ConversationTypeEnum type, String name);

    boolean existsByWorkspaceIdAndTypeAndNameAndDeletedFalseAndIdNot(UUID workspaceId, ConversationTypeEnum type, String name, UUID id);

    Optional<ConversationEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    Optional<ConversationEntity> findByIdAndWorkspaceIdAndDeletedFalse(UUID id, UUID workspaceId);

    List<ConversationEntity> findAllByWorkspaceIdAndTypeAndDeletedFalse(UUID workspaceId, ConversationTypeEnum type);

    Optional<ConversationEntity> findByWorkspaceIdAndTypeAndDirectKeyAndDeletedFalse(UUID workspaceId, ConversationTypeEnum type, String directKey);

    @Query("""
        SELECT c FROM ConversationEntity c
        JOIN c.members m
        WHERE c.workspaceId = :workspaceId AND c.type = :type AND m.userId = :userId
        ORDER BY c.updatedAt DESC
        """)
    List<ConversationEntity> findAllByWorkspaceIdAndTypeAndMemberUserId(
        @Param("workspaceId") UUID workspaceId,
        @Param("type") ConversationTypeEnum type,
        @Param("userId") UUID userId);
}
