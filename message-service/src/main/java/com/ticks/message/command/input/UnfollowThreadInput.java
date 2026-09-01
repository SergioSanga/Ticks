package com.ticks.message.command.input;

import java.util.UUID;

public record UnfollowThreadInput(
    UUID conversationId,
    UUID threadId,
    UUID userId
) {
}
