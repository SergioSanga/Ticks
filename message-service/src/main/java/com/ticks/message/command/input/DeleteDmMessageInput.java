package com.ticks.message.command.input;

import java.util.UUID;

public record DeleteDmMessageInput(
	UUID dmId,
	UUID messageId,
	UUID userId) {

}
