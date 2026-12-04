package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record ConversationResponseDto(
    @Schema(description = "Conversation identifier")
    UUID id,

    @Schema(description = "Workspace identifier")
    UUID workspaceId,

    @Schema(description = "Participant user identifiers")
    Set<UUID> participantIds,

    @Schema(description = "Creation timestamp")
    LocalDateTime createdAt,

    @Schema(description = "Last update timestamp")
    LocalDateTime updatedAt,

    @Schema(description = "Whether the conversation is pinned for the requesting user")
    boolean pinned
) {}
