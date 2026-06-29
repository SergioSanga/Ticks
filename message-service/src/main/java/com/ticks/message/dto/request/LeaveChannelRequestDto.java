package com.ticks.message.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record LeaveChannelRequestDto(
    @Schema(description = "New owner ID (required if current user is the owner)")
    UUID newOwnerId
) {}
