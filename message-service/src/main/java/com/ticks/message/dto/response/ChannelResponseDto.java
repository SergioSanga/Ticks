package com.ticks.message.dto.response;

import com.ticks.message.entity.Channel;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Set;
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
        Channel.ChannelType visibility,
        @Schema(description = "Creator user identifier")
        UUID createdBy,
        @Schema(description = "Creation timestamp")
        LocalDateTime createdAt,
        @Schema(description = "Last update timestamp")
        LocalDateTime updatedAt,
        @Schema(description = "Member user identifiers")
        Set<UUID> memberUserIds
) {
    public ChannelResponseDto(UUID id, UUID workspaceId, String name, String description,
                               Channel.ChannelType visibility, UUID createdBy,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(id, workspaceId, name, description, visibility, createdBy, createdAt, updatedAt, Set.of());
    }
}
