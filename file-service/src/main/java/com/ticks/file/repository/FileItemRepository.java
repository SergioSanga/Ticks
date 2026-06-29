package com.ticks.file.repository;

import com.ticks.file.entity.FileItemEntity;
import com.ticks.file.enums.FileTypeEnum;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FileItemRepository extends JpaRepository<FileItemEntity, UUID> {

    List<FileItemEntity> findByWorkspaceId(UUID workspaceId);

    List<FileItemEntity> findByParentId(UUID parentId);

    List<FileItemEntity> findByWorkspaceIdAndType(UUID workspaceId, FileTypeEnum type);

    Optional<FileItemEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    boolean existsByParentIdAndName(UUID parentId, String name);
}
