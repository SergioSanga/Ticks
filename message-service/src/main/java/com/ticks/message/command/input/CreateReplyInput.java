package com.ticks.message.command.input;

import com.ticks.message.dto.request.CreateMessageRequestDto;

import java.util.UUID;

public record CreateReplyInput(
	UUID conversationId,
	UUID messageId,
	UUID userId,
	CreateMessageRequestDto request) {

	}
