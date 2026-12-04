package com.ticks.notification.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(description = "Standard API error response")
public record ApiError(
        @Schema(description = "HTTP status code", example = "400")
        int status,

        @Schema(description = "Error summary", example = "Bad Request")
        String error,

        @Schema(description = "Human-readable error message")
        String message,

        @Schema(description = "Request path")
        String path,

        @Schema(description = "Timestamp when the error occurred")
        LocalDateTime timestamp
) {
    public ApiError(int status, String error, String message, String path) {
        this(status, error, message, path, LocalDateTime.now());
    }
}
