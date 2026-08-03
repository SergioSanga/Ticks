package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.ToString;

public record ChangePasswordRequest(
    @Schema(description = "Current password")
    @NotBlank
    @ToString.Exclude
    String currentPassword,

    @Schema(description = "New password (min 8 characters)", example = "NewPass123!")
    @NotBlank
    @Size(min = 8, max = 128, message = "{validation.password.size}")
    @ToString.Exclude
    String newPassword
) {}
