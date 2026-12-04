package com.ticks.message.controller;

import java.util.List;
import java.util.UUID;

import com.ticks.message.command.direct.GetDirectConversationsCommand;
import com.ticks.message.command.direct.OpenDirectConversationCommand;
import com.ticks.message.command.direct.SetDirectConversationPinnedCommand;
import com.ticks.message.command.input.GetDirectConversationsInput;
import com.ticks.message.command.input.OpenDirectConversationInput;
import com.ticks.message.command.input.SetConversationPinnedInput;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.ConversationResponseDto;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Direct Conversations", description = "Direct-message conversation identity endpoints (opening/listing). Message send/read/edit/delete is served by the unified conversation message endpoints.")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class DirectConversationController {

	private final OpenDirectConversationCommand openDirectConversationCommand;
	private final GetDirectConversationsCommand getDirectConversationsCommand;
	private final SetDirectConversationPinnedCommand setDirectConversationPinnedCommand;

	public DirectConversationController(
		OpenDirectConversationCommand openDirectConversationCommand,
		GetDirectConversationsCommand getDirectConversationsCommand,
		SetDirectConversationPinnedCommand setDirectConversationPinnedCommand
	) {
		this.openDirectConversationCommand = openDirectConversationCommand;
		this.getDirectConversationsCommand = getDirectConversationsCommand;
		this.setDirectConversationPinnedCommand = setDirectConversationPinnedCommand;
	}

	@PostMapping(ApiRoutes.DIRECT_CONVERSATION_OPEN)
	@Operation(summary = "Open a direct-message conversation with a user")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Conversation opened or returned"),
		@ApiResponse(responseCode = "404", description = "User not found")
	})
	public ResponseEntity<ConversationResponseDto> open(
		@Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@Parameter(in = ParameterIn.PATH, description = "Target user ID") @PathVariable UUID targetUserId,
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		ConversationResponseDto response = openDirectConversationCommand
			.execute(new OpenDirectConversationInput(workspaceId, userId, targetUserId));

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@GetMapping(ApiRoutes.DIRECT_CONVERSATIONS)
	@Operation(summary = "List direct-message conversations in the current workspace")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Conversations returned")
	})
	public ResponseEntity<List<ConversationResponseDto>> listConversations(
		@Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		return ResponseEntity.ok(getDirectConversationsCommand
			.execute(new GetDirectConversationsInput(workspaceId, userId)));
	}

	@PostMapping(ApiRoutes.CONVERSATION_PIN)
	@Operation(summary = "Pin a direct-message conversation", description = "Marks a conversation as pinned for the current user.")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Conversation pinned"),
		@ApiResponse(responseCode = "403", description = "User is not a participant of this conversation"),
		@ApiResponse(responseCode = "404", description = "Conversation not found")
	})
	public ResponseEntity<ConversationResponseDto> pin(
		@Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		ConversationResponseDto response = setDirectConversationPinnedCommand
			.execute(new SetConversationPinnedInput(workspaceId, conversationId, userId, true));

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}

	@DeleteMapping(ApiRoutes.CONVERSATION_PIN)
	@Operation(summary = "Unpin a direct-message conversation", description = "Removes the pinned mark from a conversation for the current user.")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Conversation unpinned"),
		@ApiResponse(responseCode = "403", description = "User is not a participant of this conversation"),
		@ApiResponse(responseCode = "404", description = "Conversation not found")
	})
	public ResponseEntity<ConversationResponseDto> unpin(
		@Parameter(in = ParameterIn.HEADER, description = "Workspace identifier", required = true)
		@RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
	) {
		ConversationResponseDto response = setDirectConversationPinnedCommand
			.execute(new SetConversationPinnedInput(workspaceId, conversationId, userId, false));

		return ResponseEntity.status(HttpStatus.OK).body(response);
	}
}
