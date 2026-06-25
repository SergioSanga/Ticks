package com.ticks.message.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.command.input.GetDmMessagesInput;
import com.ticks.message.command.input.OpenDirectMessageInput;
import com.ticks.message.command.input.SendDmMessageInput;
import com.ticks.message.command.message.dm.GetDirectConversationsCommand;
import com.ticks.message.command.message.dm.GetDmMessagesCommand;
import com.ticks.message.command.message.dm.OpenDirectMessageCommand;
import com.ticks.message.command.message.dm.SendDmMessageCommand;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;

import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

@RestController
@RequestMapping(ApiRoutes.DIRECT_MESSAGES)
public class DirectMessageController {
	private final OpenDirectMessageCommand openDirectMessageCommand;
	private final SendDmMessageCommand sendDmMessageCommand;
	private final GetDirectConversationsCommand getDirectConversationsCommand;
	private final GetDmMessagesCommand getDmMessagesCommand;

	public DirectMessageController(
		OpenDirectMessageCommand openDirectMessageCommand,
		SendDmMessageCommand sendDmMessageCommand,
		GetDirectConversationsCommand getDirectConversationsCommand,
		GetDmMessagesCommand getDmMessagesCommand
	) {
		this.openDirectMessageCommand = openDirectMessageCommand;
		this.sendDmMessageCommand  = sendDmMessageCommand;
		this.getDirectConversationsCommand = getDirectConversationsCommand;
		this.getDmMessagesCommand = getDmMessagesCommand;
	}

	@PostMapping(ApiRoutes.DM_OPEN)
	public ResponseEntity<DirectMessageResponseDto> open(
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@PathVariable UUID targetUserId
	) {
		DirectMessageResponseDto response = openDirectMessageCommand
			.execute(new OpenDirectMessageInput(workspaceId, userId, targetUserId));

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping
	public ResponseEntity<List<DirectMessageResponseDto>> listConversations(
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		return ResponseEntity.ok(getDirectConversationsCommand
			.execute(new GetDirectConversationsInput(workspaceId, userId)));
	}

	@PostMapping(ApiRoutes.DM_MESSAGES)
	public ResponseEntity<DmMessageResponseDto> sendMessage(
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@PathVariable UUID dmId,
		@Valid @RequestBody CreateDmMessageRequestDto request
	) {
		DmMessageResponseDto response = sendDmMessageCommand.
			execute(new SendDmMessageInput(workspaceId, dmId, userId, request));

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping(ApiRoutes.DM_MESSAGES)
	public ResponseEntity<List<DmMessageResponseDto>> listMessages(
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@PathVariable UUID dmId
	) {
		return ResponseEntity.ok(getDmMessagesCommand.
			execute(new GetDmMessagesInput(workspaceId, dmId, userId)));
	}
}
