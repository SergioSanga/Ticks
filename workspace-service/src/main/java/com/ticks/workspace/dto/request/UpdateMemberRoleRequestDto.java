package com.ticks.workspace.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateMemberRoleRequestDto(
        @NotBlank(message = "{validation.workspace.role.required}")
        String role
) {}
