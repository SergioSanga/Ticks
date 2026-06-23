package com.ticks.workspace.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WorkspaceRequestDto(
        @NotBlank(message = "{validation.workspace.name.required}")
        @Size(min = 2, max = 100, message = "{validation.workspace.name.size}")
        String name,

        @Size(max = 500, message = "{validation.workspace.icon.size}")
        String icon
) {}
