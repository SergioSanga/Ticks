package com.ticks.auth.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.ToString;

public record LoginRequest(
    @Schema(description = "User email", example = "user@ticks.com")
    @NotBlank
    String email,

    @Schema(description = "User password", example = "Test1234!")
    @NotBlank
    @ToString.Exclude
    String password
) {}
