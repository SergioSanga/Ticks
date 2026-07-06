package com.ticks.message.dto.response;

import com.ticks.message.constants.ChannelVisibilityEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

public record ChannelResponseDto(
        @Schema(description = "Channel identifier")
        UUID id,
        @Schema(description = "Workspace identifier")
        UUID workspaceId,
        @Schema(description = "Channel name")
        String name,
        @Schema(description = "Channel description")
        String description,
        @Schema(description = "Channel visibility")
        ChannelVisibilityEnum visibility,
        @Schema(description = "Creator user identifier")
        UUID createdBy,
        @Schema(description = "Creation timestamp")
        LocalDateTime createdAt,
        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt,
        @Schema(description = "Whether the channel is favorited by the current user")
        Boolean favorite
) {
    public ChannelResponseDto(UUID id, UUID workspaceId, String name, String description,
                              ChannelVisibilityEnum visibility, UUID createdBy,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, workspaceId, name, description, visibility, createdBy, createdAt, updatedAt, false);
    }
}
