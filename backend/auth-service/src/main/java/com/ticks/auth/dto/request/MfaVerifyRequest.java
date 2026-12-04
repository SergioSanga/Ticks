package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.ToString;

public record MfaVerifyRequest(
    @Schema(description = "Challenge token received from send-code")
    @NotBlank @ToString.Exclude String challengeToken,

    @Schema(description = "6-digit MFA code", example = "482917")
    @NotBlank @ToString.Exclude String code
) {}
