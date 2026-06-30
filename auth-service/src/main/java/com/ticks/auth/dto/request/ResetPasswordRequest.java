package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @Schema(description = "Challenge token received from verify-reset-code")
    @NotBlank String challengeToken,

    @Schema(description = "New password (min 8 characters)", example = "NewPass123!")
    @NotBlank @Size(min = 8, max = 128) String newPassword
) {}
