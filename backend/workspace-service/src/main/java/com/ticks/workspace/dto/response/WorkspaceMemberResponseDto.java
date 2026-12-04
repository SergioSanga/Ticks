package com.ticks.workspace.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Workspace member information")
public record WorkspaceMemberResponseDto(
    @Schema(description = "Membership ID")
    UUID id,

    @Schema(description = "User ID")
    UUID userId,

    @Schema(description = "Username")
    String username,

    @Schema(description = "Display name")
    String name,

    @Schema(description = "Role name", example = "ADMIN")
    String roleName,

    @Schema(description = "When the member joined")
    LocalDateTime createdAt,

    @Schema(description = "Whether the member is active")
    boolean isActive
) {}
