package com.ticks.message.command.input;

import com.ticks.message.dto.request.ChannelPatchRequestDto;

import java.util.UUID;

public record PatchChannelInput(UUID workspaceId, UUID channelId, UUID userId, String workspaceRole, ChannelPatchRequestDto request) {
}
