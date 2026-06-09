package com.ticks.message.command.input;

import java.util.UUID;

public record SetFavoriteChannelInput(
        UUID workspaceId,
        UUID channelId,
        UUID userId,
        boolean favorite
) {
}
