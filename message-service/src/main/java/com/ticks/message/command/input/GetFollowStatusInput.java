package com.ticks.message.command.input;

import java.util.UUID;

public record GetFollowStatusInput(
    UUID conversationId,
    UUID threadId,
    UUID userId
) {
}
