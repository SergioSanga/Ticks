package com.ticks.message.command.input;

import com.ticks.message.dto.request.ChannelVisibilityRequestDto;

import java.util.UUID;

public record UpdateChannelVisibilityInput(UUID workspaceId, UUID channelId, UUID userId, String workspaceRole, ChannelVisibilityRequestDto request) {
}
