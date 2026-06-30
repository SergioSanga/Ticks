package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record ResetChallengeResponse(
    @Schema(description = "Challenge token for password reset flow")
    String challengeToken
) {}
