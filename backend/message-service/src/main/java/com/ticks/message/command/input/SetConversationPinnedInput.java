package com.ticks.message.command.input;

import java.util.UUID;

public record SetConversationPinnedInput(
        UUID workspaceId,
        UUID conversationId,
        UUID userId,
        boolean pinned
) {
}
