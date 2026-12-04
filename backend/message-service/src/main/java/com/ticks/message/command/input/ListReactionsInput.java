package com.ticks.message.command.input;

import java.util.UUID;

public record ListReactionsInput(
    UUID conversationId,
    UUID messageId,
    UUID userId
) {}
