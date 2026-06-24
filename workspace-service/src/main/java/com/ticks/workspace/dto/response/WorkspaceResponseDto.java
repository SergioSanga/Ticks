package com.ticks.workspace.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record WorkspaceResponseDto(
        UUID id,
        String name,
        String slug,
        String icon,
        String inviteCode,
        UUID createdBy,
        UUID ownerId,
        int memberCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {}