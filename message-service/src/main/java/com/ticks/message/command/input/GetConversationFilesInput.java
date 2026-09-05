package com.ticks.message.command.input;

import java.util.UUID;

public record GetConversationFilesInput(
	UUID conversationId,
	UUID userId,
	int limit) {
}
