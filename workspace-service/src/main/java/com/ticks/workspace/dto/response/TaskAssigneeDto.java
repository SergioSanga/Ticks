package com.ticks.workspace.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(description = "Task assignee summary")
public record TaskAssigneeDto(
        @Schema(description = "Assignee relationship ID")
        UUID id,
        @Schema(description = "User ID")
        UUID userId,
        @Schema(description = "Username of the assignee")
        String username,
        @Schema(description = "Display name of the assignee")
        String name
) {}
