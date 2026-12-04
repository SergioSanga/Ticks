package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.ToString;

public record LogoutRequest(
    @Schema(description = "JWT refresh token to invalidate")
    @NotBlank
    @ToString.Exclude
    String refreshToken
) {}
