package com.ticks.auth.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
    @Schema(description = "User identifier")
    UUID id,

    @Schema(description = "Username")
    String username,

    @Schema(description = "User email")
    String email,

    @Schema(description = "Display name")
    String name,

    @Schema(description = "Avatar URL")
    String avatarUrl,

    @Schema(description = "User status (ONLINE, AWAY, OFFLINE)")
    String status,

    @Schema(description = "Account creation timestamp")
    LocalDateTime createdAt,

    @Schema(description = "Last update timestamp")
    LocalDateTime updatedAt
) {}
