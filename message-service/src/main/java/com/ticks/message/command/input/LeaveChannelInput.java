package com.ticks.message.command.input;

import java.util.UUID;

public record LeaveChannelInput(UUID workspaceId, UUID channelId, UUID userId) {
}
