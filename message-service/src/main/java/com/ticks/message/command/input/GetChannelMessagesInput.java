package com.ticks.message.command.input;

import java.time.LocalDateTime;
import java.util.UUID;

public record GetChannelMessagesInput(
	UUID channelId, 
	UUID userId, 
	LocalDateTime before, 
	int limit) {
}
