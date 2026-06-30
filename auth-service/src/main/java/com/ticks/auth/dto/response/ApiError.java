package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record ApiError(
    @Schema(description = "HTTP status code")
    int status,

    @Schema(description = "Error type")
    String error,

    @Schema(description = "Error description")
    String message,

    @Schema(description = "Request path")
    String path,

    @Schema(description = "Error timestamp")
    LocalDateTime timestamp
) {
    public ApiError(int status, String error, String message, String path) {
        this(status, error, message, path, LocalDateTime.now());
    }
}
