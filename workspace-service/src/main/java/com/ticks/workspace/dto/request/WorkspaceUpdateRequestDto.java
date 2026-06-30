package com.ticks.workspace.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

@Schema(description = "Workspace update request")
public record WorkspaceUpdateRequestDto(
        @Schema(description = "Workspace name", example = "My Team")
        @Size(min = 2, max = 100, message = "{validation.workspace.name.size}")
        String name,

        @Schema(description = "Workspace icon URL", example = "https://example.com/icon.png")
        @Size(max = 500, message = "{validation.workspace.icon.size}")
        String icon
) {}
