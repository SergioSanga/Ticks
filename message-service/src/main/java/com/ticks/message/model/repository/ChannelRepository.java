package com.ticks.message.model.repository;

import com.ticks.message.model.entity.ChannelEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChannelRepository extends JpaRepository<ChannelEntity, UUID> {

    boolean existsByWorkspaceIdAndName(UUID workspaceId, String name);

    boolean existsByWorkspaceIdAndNameAndIdNot(UUID workspaceId, String name, UUID id);

    Optional<ChannelEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    Optional<ChannelEntity> findByIdAndWorkspaceIdAndDeletedFalse(UUID id, UUID workspaceId);

    List<ChannelEntity> findAllByWorkspaceIdAndDeletedFalse(UUID workspaceId);
}
