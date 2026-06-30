package com.ticks.workspace.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record WorkspaceMemberResponseDto(
    UUID id,
    UUID userId,
    String username,
    String name,
    String roleName,
    LocalDateTime createdAt,
    boolean isActive
) {}
