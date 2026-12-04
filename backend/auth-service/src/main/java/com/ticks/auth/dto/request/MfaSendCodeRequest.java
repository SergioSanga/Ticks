package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record MfaSendCodeRequest(
    @Schema(description = "User ID for MFA code request")
    @NotBlank String userId
) {}
