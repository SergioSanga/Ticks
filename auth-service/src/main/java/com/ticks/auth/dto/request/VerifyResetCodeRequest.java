package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyResetCodeRequest(
    @Schema(description = "Challenge token received from forgot-password")
    @NotBlank String challengeToken,

    @Schema(description = "6-digit reset code", example = "482917")
    @NotBlank @Size(min = 6, max = 6) String code
) {}
