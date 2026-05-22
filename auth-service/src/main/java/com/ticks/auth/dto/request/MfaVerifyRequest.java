package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;

public record MfaVerifyRequest(
    @NotBlank String challengeToken,
    @NotBlank String code
) {}
