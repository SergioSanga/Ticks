package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record MfaStatusResponse(
    @Schema(description = "Whether MFA is enabled for the user")
    boolean enabled,

    @Schema(description = "MFA method (e.g. email)")
    String method,

    @Schema(description = "Email registered for MFA")
    String email
) {}
