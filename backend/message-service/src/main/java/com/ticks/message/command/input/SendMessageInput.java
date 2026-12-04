package com.ticks.message.command.input;

import java.util.UUID;

import com.ticks.message.dto.request.CreateMessageRequestDto;

public record SendMessageInput(
	UUID conversationId,
	UUID userId,
	CreateMessageRequestDto request
) {

}
