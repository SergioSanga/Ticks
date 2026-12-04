package com.ticks.message.command.input;

import java.util.UUID;

public record GetChannelMembersInput(
        UUID workspaceId,
        UUID channelId,
        UUID userId
) {
}
