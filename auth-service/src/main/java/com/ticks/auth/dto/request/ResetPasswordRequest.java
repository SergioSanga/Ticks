package com.ticks.auth.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @NotBlank String challengeToken,
    @NotBlank @Size(min = 8, max = 128) String newPassword
) {}
