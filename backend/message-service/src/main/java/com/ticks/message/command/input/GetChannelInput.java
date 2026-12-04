package com.ticks.message.command.input;

import java.util.UUID;

public record GetChannelInput(UUID workspaceId, UUID channelId, UUID userId) {
}
