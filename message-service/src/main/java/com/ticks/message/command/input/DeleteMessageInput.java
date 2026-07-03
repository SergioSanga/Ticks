package com.ticks.message.command.input;

import java.util.UUID;

public record DeleteMessageInput(
	UUID channelId,
	UUID messageId,
	UUID userId) {

}
