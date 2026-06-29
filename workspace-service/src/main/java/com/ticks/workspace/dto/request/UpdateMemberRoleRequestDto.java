package com.ticks.workspace.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Member role update request")
public record UpdateMemberRoleRequestDto(
        @Schema(description = "New role name", example = "ADMIN")
        @NotBlank(message = "{validation.workspace.role.required}")
        String role
) {}
