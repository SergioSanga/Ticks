package com.ticks.message.controller;


import com.ticks.message.command.input.GetChannelMessagesInput;
import com.ticks.message.command.input.SendChannelMessageInput;
import com.ticks.message.command.message.GetChannelMessagesCommand;
import com.ticks.message.command.message.SendChannelMessageCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.CHANNEL_MESSAGES)
@Tag(name = "Messages", description = "Channel message endpoints")
@SecurityRequirement(name = OpenApiConfig.USER_ID_SECURITY_SCHEME)
public class MessageController {

	private final SendChannelMessageCommand sendChannelMessageCommand;
	private final GetChannelMessagesCommand getChannelMessagesCommand;

	public MessageController(
		SendChannelMessageCommand sendChannelMessageCommand,
		GetChannelMessagesCommand getChannelMessagesCommand) {
		this.sendChannelMessageCommand = sendChannelMessageCommand;
		this.getChannelMessagesCommand = getChannelMessagesCommand;
	}

	@PostMapping
	@Operation(summary = "Send a message to a channel")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Message sent successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid input"),
		@ApiResponse(responseCode = "403", description = "Not a member of this channel")
	})
	public ResponseEntity<MessageResponseDto> send(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@Valid @RequestBody CreateMessageRequestDto request
	) {
		MessageResponseDto response = sendChannelMessageCommand.execute(
                new SendChannelMessageInput(channelId, userId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping
	@Operation(summary = "Get messages from a channel")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Messages returned successfully")
	})
	public ResponseEntity<List<MessageResponseDto>> list(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId
	) {
		return ResponseEntity.ok(getChannelMessagesCommand.execute(
                new GetChannelMessagesInput(channelId, userId)));
	}
}
