package com.ticks.message.command.input;

import com.ticks.message.dto.request.ChannelUpdateRequestDto;

import java.util.UUID;

public record UpdateChannelInput(UUID workspaceId, UUID channelId, UUID userId, String workspaceRole, ChannelUpdateRequestDto request) {
}
