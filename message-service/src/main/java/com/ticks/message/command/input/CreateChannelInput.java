package com.ticks.message.command.input;

import com.ticks.message.dto.request.ChannelCreateRequestDto;

import java.util.UUID;

public record CreateChannelInput(UUID workspaceId, UUID creatorId, ChannelCreateRequestDto request) {
}
