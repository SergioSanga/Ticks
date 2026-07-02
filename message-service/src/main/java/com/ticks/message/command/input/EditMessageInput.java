package com.ticks.message.command.input;

import com.ticks.message.dto.request.UpdateMessageRequestDto;

import java.util.UUID;

public record EditMessageInput(
	UUID channelId,
	UUID messageId,
	UUID userId,
	UpdateMessageRequestDto request) {

}
