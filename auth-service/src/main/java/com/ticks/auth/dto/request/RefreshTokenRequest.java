package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.ToString;

public record RefreshTokenRequest(
    @Schema(description = "JWT refresh token")
    @NotBlank
    @ToString.Exclude
    String refreshToken
) {}
