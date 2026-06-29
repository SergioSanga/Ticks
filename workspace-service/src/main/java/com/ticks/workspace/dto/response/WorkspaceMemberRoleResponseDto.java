package com.ticks.workspace.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Member role information")
public record WorkspaceMemberRoleResponseDto(
    @Schema(description = "Role name", example = "ADMIN")
    String role
) {}
