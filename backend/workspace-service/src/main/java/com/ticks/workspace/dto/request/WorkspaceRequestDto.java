package com.ticks.workspace.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Workspace creation request")
public record WorkspaceRequestDto(
        @Schema(description = "Workspace name", example = "My Team")
        @NotBlank(message = "{validation.workspace.name.required}")
        @Size(min = 2, max = 100, message = "{validation.workspace.name.size}")
        String name,

        @Schema(description = "Workspace icon URL", example = "https://example.com/icon.png")
        @Size(max = 500, message = "{validation.workspace.icon.size}")
        String icon
) {}
