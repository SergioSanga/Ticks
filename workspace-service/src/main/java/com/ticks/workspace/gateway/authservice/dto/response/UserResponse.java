package com.ticks.workspace.gateway.authservice.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String username,
    String email,
    String name,
    String avatarUrl,
    String status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
