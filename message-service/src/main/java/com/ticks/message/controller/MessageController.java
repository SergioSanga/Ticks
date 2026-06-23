package com.ticks.message.controller;


import com.ticks.message.command.input.SendChannelMessageInput;
import com.ticks.message.command.message.SendChannelMessageCommand;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;

import jakarta.validation.Valid;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.CHANNEL_MESSAGES)
public class MessageController {

	private final SendChannelMessageCommand sendChannelMessageCommand;

	public MessageController(SendChannelMessageCommand sendChannelMessageCommand) {
		this.sendChannelMessageCommand = sendChannelMessageCommand;
	}

	@PostMapping
	public ResponseEntity<MessageResponseDto> send(
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@PathVariable UUID channelId,
		@Valid @RequestBody CreateMessageRequestDto request
	) {
		MessageResponseDto response = sendChannelMessageCommand.execute(
                new SendChannelMessageInput(workspaceId, channelId, userId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}
}
