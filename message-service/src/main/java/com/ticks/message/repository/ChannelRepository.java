package com.ticks.message.repository;

import com.ticks.message.entity.ChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChannelRepository extends JpaRepository<ChannelEntity, UUID> {

    boolean existsByWorkspaceIdAndNameAndDeletedFalse(UUID workspaceId, String name);

    boolean existsByWorkspaceIdAndNameAndDeletedFalseAndIdNot(UUID workspaceId, String name, UUID id);

    Optional<ChannelEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    Optional<ChannelEntity> findByIdAndWorkspaceIdAndDeletedFalse(UUID id, UUID workspaceId);

    List<ChannelEntity> findAllByWorkspaceIdAndDeletedFalse(UUID workspaceId);
}
