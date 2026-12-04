package com.ticks.message.command.input;

import java.time.LocalDateTime;
import java.util.UUID;

public record GetMessagesInput(
	UUID conversationId,
	UUID userId,
	LocalDateTime before,
	int limit) {
}
