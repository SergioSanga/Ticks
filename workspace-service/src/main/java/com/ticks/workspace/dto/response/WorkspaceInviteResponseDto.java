package com.ticks.workspace.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Workspace information for invite code lookup")
public record WorkspaceInviteResponseDto(
    @Schema(description = "Workspace ID")
    UUID id,

    @Schema(description = "Workspace name", example = "My Team")
    String name,

    @Schema(description = "Workspace icon URL")
    String icon,

    @Schema(description = "Number of members")
    int memberCount
) {}
