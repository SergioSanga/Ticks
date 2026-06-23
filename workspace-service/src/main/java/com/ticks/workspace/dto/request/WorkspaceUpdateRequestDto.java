package com.ticks.workspace.dto.request;

import jakarta.validation.constraints.Size;

public record WorkspaceUpdateRequestDto(
        @Size(min = 2, max = 100, message = "The name must be between 2 and 100 characters long")
        String name,

        @Size(max = 500, message = "The icon URL cannot exceed 500 characters")
        String icon
) {}
