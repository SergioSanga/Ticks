package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

public record DirectMessageResponseDto(
    @Schema(description = "DM conversation ID")
    UUID id,

    @Schema(description = "Workspace ID")
    UUID workspaceId,

    @Schema(description = "First participant user ID")
    UUID user1Id,

    @Schema(description = "Second participant user ID")
    UUID user2Id,

    @Schema(description = "Creation timestamp")
    LocalDateTime createdAt,

    @Schema(description = "Last update timestamp")
    LocalDateTime updatedAt
) {}
