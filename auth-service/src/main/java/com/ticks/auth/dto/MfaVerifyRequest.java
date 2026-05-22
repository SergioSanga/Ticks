package com.ticks.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record MfaVerifyRequest(
    @NotBlank String challengeToken,
    @NotBlank String code
) {}
