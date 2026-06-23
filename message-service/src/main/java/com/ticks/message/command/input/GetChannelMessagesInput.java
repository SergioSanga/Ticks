package com.ticks.message.command.input;

import java.util.UUID;

public record GetChannelMessagesInput(UUID workspaceId, UUID channelId, UUID userId) {
}
