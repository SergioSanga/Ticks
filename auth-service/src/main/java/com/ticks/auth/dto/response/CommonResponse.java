package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Standard API error response")
public record CommonResponse(
        @Schema(description = "Error code", example = "VALIDATION_ERROR")
        String code,
        @Schema(description = "Human-readable error message", example = "Invalid email or password")
        String message
) {}
