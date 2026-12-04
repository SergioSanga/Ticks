package com.ticks.message.command.input;

import java.util.UUID;

public record DeleteMessageInput(
	UUID conversationId,
	UUID messageId,
	UUID userId) {

}
