package com.ticks.file.dto.response;

import com.ticks.file.enums.FileTypeEnum;

import java.time.LocalDateTime;
import java.util.UUID;

public record FileItemResponse(
        UUID id,
        UUID workspaceId,
        UUID parentId,
        FileTypeEnum type,
        String name,
        UUID createdBy,
        Boolean favorite,
        Long fileSize,
        String mimeType,
        String url,
        String thumbnailUrl,
        String category,
        String color,
        String icon,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}
