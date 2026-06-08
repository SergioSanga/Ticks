package com.ticks.message.command.input;

import java.util.UUID;

public record JoinChannelInput(UUID workspaceId, UUID channelId, UUID userId) {
}
