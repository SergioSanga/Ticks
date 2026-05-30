package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record VerifyResetCodeRequest(
    @NotBlank String challengeToken,
    @NotBlank @Size(min = 6, max = 6) String code
) {}
