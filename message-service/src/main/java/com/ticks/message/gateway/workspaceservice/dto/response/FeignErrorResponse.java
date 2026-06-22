package com.ticks.message.gateway.workspaceservice.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@Schema(description = "Error response for downstream service failures")
public record FeignErrorResponse(
        @Schema(description = "HTTP status code", example = "404")
        int status,
        @Schema(description = "Error summary", example = "Not Found")
        String error,
        @Schema(description = "Error message from downstream service")
        String message,
        @Schema(description = "Name of the downstream service", example = "workspace-service")
        String downstreamService,
        @Schema(description = "HTTP status returned by downstream service", example = "404")
        int downstreamStatus,
        @Schema(description = "Request path in the downstream service")
        String downstreamPath,
        @Schema(description = "Original request path in this service")
        String path,
        @Schema(description = "Timestamp when the error occurred")
        LocalDateTime timestamp) {
}
