package com.ticks.message.dto.transfer;

import com.ticks.message.entity.Channel;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

public record ChannelDto(
        UUID id,
        UUID workspaceId,
        String name,
        String description,
        Channel.ChannelType type,
        UUID createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Set<UUID> memberUserIds,
        Boolean favorite
) {
    public ChannelDto(UUID id, UUID workspaceId, String name, String description,
                      Channel.ChannelType type, UUID createdBy,
                      LocalDateTime createdAt, LocalDateTime updatedAt,
                      Set<UUID> memberUserIds) {
        this(id, workspaceId, name, description, type, createdBy, createdAt, updatedAt, memberUserIds, false);
    }
}
