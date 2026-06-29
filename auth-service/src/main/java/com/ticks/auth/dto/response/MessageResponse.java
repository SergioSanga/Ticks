package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record MessageResponse(
    @Schema(description = "Response message")
    String message
) {}
