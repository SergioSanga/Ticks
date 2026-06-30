package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LogoutRequest(
    @Schema(description = "JWT refresh token to invalidate")
    @NotBlank
    String refreshToken
) {}
