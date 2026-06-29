package com.ticks.workspace.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "Workspace details")
public record WorkspaceResponseDto(
        @Schema(description = "Workspace ID")
        UUID id,

        @Schema(description = "Workspace name", example = "My Team")
        String name,

        @Schema(description = "URL-friendly workspace slug")
        String slug,

        @Schema(description = "Workspace icon URL")
        String icon,

        @Schema(description = "Invite code for joining")
        String inviteCode,

        @Schema(description = "ID of the creating user")
        UUID createdBy,

        @Schema(description = "ID of the workspace owner")
        UUID ownerId,

        @Schema(description = "Number of members")
        int memberCount,

        @Schema(description = "Creation timestamp")
        LocalDateTime createdAt,

        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt
) {}