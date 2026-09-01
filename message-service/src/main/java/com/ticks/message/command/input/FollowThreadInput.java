package com.ticks.message.command.input;

import java.util.UUID;

public record FollowThreadInput(
    UUID conversationId,
    UUID threadId,
    UUID userId
) {
}
