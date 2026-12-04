package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record MfaVerifyResponse(
    @Schema(description = "Whether the MFA code is valid")
    boolean valid,

    @Schema(description = "Authenticated user ID (when valid)")
    String userId,

    @Schema(description = "Error message (when invalid)")
    String error
) {}
