package com.ticks.message.command.input;

import java.util.UUID;

public record RemoveReactionInput(
    UUID conversationId,
    UUID messageId,
    UUID userId,
    String emoji
) {}
