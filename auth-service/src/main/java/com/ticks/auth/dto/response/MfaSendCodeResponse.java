package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record MfaSendCodeResponse(
    @Schema(description = "Challenge token for MFA verification")
    String challengeToken
) {}
