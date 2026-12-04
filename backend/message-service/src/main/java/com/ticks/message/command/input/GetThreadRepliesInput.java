package com.ticks.message.command.input;

import java.util.UUID;

public record GetThreadRepliesInput(UUID conversationId, UUID messageId, UUID userId) {}
