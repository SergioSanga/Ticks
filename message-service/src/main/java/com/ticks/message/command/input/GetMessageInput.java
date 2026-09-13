package com.ticks.message.command.input;

import java.util.UUID;

public record GetMessageInput(UUID conversationId, UUID messageId, UUID userId) {
}
