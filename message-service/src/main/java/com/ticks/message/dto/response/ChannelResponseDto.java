package com.ticks.message.dto.response;

import com.ticks.message.entity.Channel;

import java.time.LocalDateTime;
import java.util.UUID;

public record ChannelResponseDto(
        UUID id,
        UUID workspaceId,
        String name,
        String description,
        Channel.ChannelType visibility,
        UUID createdBy,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}