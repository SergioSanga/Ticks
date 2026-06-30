package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record UsernameAvailabilityResponse(
    @Schema(description = "Whether the username is available")
    boolean available
) {}
