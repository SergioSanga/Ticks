package com.ticks.message.controller;

import java.util.List;
import java.util.UUID;

import com.ticks.message.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.ticks.message.command.input.DeleteDmMessageInput;
import com.ticks.message.command.input.EditDmMessageInput;
import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.command.input.GetDmMessagesInput;
import com.ticks.message.command.input.OpenDirectMessageInput;
import com.ticks.message.command.input.SendDmMessageInput;
import com.ticks.message.command.message.dm.DeleteDmMessageCommand;
import com.ticks.message.command.message.dm.EditDmMessageCommand;
import com.ticks.message.command.message.dm.GetDirectConversationsCommand;
import com.ticks.message.command.message.dm.GetDmMessagesCommand;
import com.ticks.message.command.message.dm.OpenDirectMessageCommand;
import com.ticks.message.command.message.dm.SendDmMessageCommand;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.CreateDmMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.DirectMessageResponseDto;
import com.ticks.message.dto.response.DmMessageResponseDto;

import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

@RestController
@Tag(name = "Direct Messages", description = "Direct message endpoints")
@SecurityRequirement(name = OpenApiConfig.USER_ID_SECURITY_SCHEME)
public class DirectMessageController {
	private final OpenDirectMessageCommand openDirectMessageCommand;
	private final SendDmMessageCommand sendDmMessageCommand;
	private final GetDirectConversationsCommand getDirectConversationsCommand;
	private final GetDmMessagesCommand getDmMessagesCommand;
	private final EditDmMessageCommand editDmMessageCommand;
	private final DeleteDmMessageCommand deleteDmMessageCommand;

	public DirectMessageController(
		OpenDirectMessageCommand openDirectMessageCommand,
		SendDmMessageCommand sendDmMessageCommand,
		GetDirectConversationsCommand getDirectConversationsCommand,
		GetDmMessagesCommand getDmMessagesCommand,
		EditDmMessageCommand editDmMessageCommand,
		DeleteDmMessageCommand deleteDmMessageCommand
	) {
		this.openDirectMessageCommand = openDirectMessageCommand;
		this.sendDmMessageCommand  = sendDmMessageCommand;
		this.getDirectConversationsCommand = getDirectConversationsCommand;
		this.getDmMessagesCommand = getDmMessagesCommand;
		this.editDmMessageCommand = editDmMessageCommand;
		this.deleteDmMessageCommand = deleteDmMessageCommand;
	}

	@PostMapping(ApiRoutes.DM_OPEN)
	@Operation(summary = "Open a direct message conversation with a user")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Conversation opened or returned"),
		@ApiResponse(responseCode = "404", description = "User not found")
	})
	public ResponseEntity<DirectMessageResponseDto> open(
		@Parameter(in = ParameterIn.PATH, description = "Workspace ID") @PathVariable UUID workspaceId,
		@Parameter(in = ParameterIn.PATH, description = "Target user ID") @PathVariable UUID targetUserId,
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		DirectMessageResponseDto response = openDirectMessageCommand
			.execute(new OpenDirectMessageInput(workspaceId, userId, targetUserId));

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping(ApiRoutes.DIRECT_MESSAGES)
	@Operation(summary = "List DM conversations in a workspace")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Conversations returned")
	})
	public ResponseEntity<List<DirectMessageResponseDto>> listConversations(
		@Parameter(in = ParameterIn.PATH, description = "Workspace ID") @PathVariable UUID workspaceId,
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		return ResponseEntity.ok(getDirectConversationsCommand
			.execute(new GetDirectConversationsInput(workspaceId, userId)));
	}

	@PostMapping(ApiRoutes.DM_MESSAGES)
	@Operation(summary = "Send a direct message")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Message sent successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid input")
	})
	public ResponseEntity<DmMessageResponseDto> sendMessage(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "DM conversation ID") @PathVariable UUID dmId,
		@Valid @RequestBody CreateDmMessageRequestDto request
	) {
		DmMessageResponseDto response = sendDmMessageCommand.
			execute(new SendDmMessageInput(dmId, userId, request));

		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping(ApiRoutes.DM_MESSAGES)
	@Operation(summary = "List messages in a DM conversation")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Messages returned")
	})
	public ResponseEntity<List<DmMessageResponseDto>> listMessages(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "DM conversation ID") @PathVariable UUID dmId
	) {
		return ResponseEntity.ok(getDmMessagesCommand.
			execute(new GetDmMessagesInput(dmId, userId)));
	}

	@PatchMapping(ApiRoutes.DM_MESSAGE_BY_ID)
	@Operation(summary = "Edit a direct message")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Message edited successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid input"),
		@ApiResponse(responseCode = "403", description = "Not the author of this message"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<DmMessageResponseDto> editMessage(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "DM conversation ID") @PathVariable UUID dmId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId,
		@Valid @RequestBody UpdateMessageRequestDto request
	) {
		return ResponseEntity.ok(
			editDmMessageCommand.execute(new EditDmMessageInput(dmId, messageId, userId, request)));
	}

	@DeleteMapping(ApiRoutes.DM_MESSAGE_BY_ID)
	@Operation(summary = "Delete a direct message")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Message deleted successfully"),
		@ApiResponse(responseCode = "403", description = "Not the author of this message"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<DmMessageResponseDto> deleteMessage(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "DM conversation ID") @PathVariable UUID dmId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId
	) {
		return ResponseEntity.ok(
			deleteDmMessageCommand.execute(new DeleteDmMessageInput(dmId, messageId, userId)));
	}
}
