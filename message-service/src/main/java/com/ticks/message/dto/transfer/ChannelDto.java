package com.ticks.message.dto.transfer;

import com.ticks.message.constants.ChannelTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record ChannelDto(
    @Schema(description = "Channel ID")
    UUID id,

    @Schema(description = "Workspace ID")
    UUID workspaceId,

    @Schema(description = "Channel name", example = "engineering")
    String name,

    @Schema(description = "Channel description")
    String description,

    @Schema(description = "Channel visibility", example = "PUBLIC")
    ChannelTypeEnum type,

    @Schema(description = "Creator user ID")
    UUID createdBy,

    @Schema(description = "Creation timestamp")
    LocalDateTime createdAt,

    @Schema(description = "Last update timestamp")
    LocalDateTime updatedAt,

    @Schema(description = "Set of member user IDs")
    Set<UUID> memberUserIds,

    @Schema(description = "Whether the channel is favorited by the current user")
    Boolean favorite
) {
    public ChannelDto(UUID id, UUID workspaceId, String name, String description,
                      ChannelTypeEnum type, UUID createdBy,
                      LocalDateTime createdAt, LocalDateTime updatedAt,
                      Set<UUID> memberUserIds) {
        this(id, workspaceId, name, description, type, createdBy, createdAt, updatedAt, memberUserIds, false);
    }
}
