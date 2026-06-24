package com.ticks.workspace.dto.response;

import java.util.UUID;

public record WorkspaceInviteResponseDto(
    UUID id,
    String name,
    String icon,
    int memberCount
) {}
