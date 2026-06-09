package com.ticks.message.command.input;

import com.ticks.message.dto.request.LeaveChannelRequestDto;

import java.util.UUID;

public record LeaveChannelInput(UUID workspaceId, UUID channelId, UUID userId, LeaveChannelRequestDto request) {
    public LeaveChannelInput(UUID workspaceId, UUID channelId, UUID userId) {
        this(workspaceId, channelId, userId, null);
    }
}
