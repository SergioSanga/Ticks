package com.ticks.message.controller;


import com.ticks.message.command.input.CreateReplyInput;
import com.ticks.message.command.input.DeleteMessageInput;
import com.ticks.message.command.input.EditMessageInput;
import com.ticks.message.command.input.GetChannelMessagesInput;
import com.ticks.message.command.input.GetThreadRepliesInput;
import com.ticks.message.command.input.SearchMessagesInput;
import com.ticks.message.command.input.SendChannelMessageInput;
import com.ticks.message.command.message.CreateReplyCommand;
import com.ticks.message.command.message.DeleteMessageCommand;
import com.ticks.message.command.message.EditMessageCommand;
import com.ticks.message.command.message.GetChannelMessagesCommand;
import com.ticks.message.command.message.GetThreadRepliesCommand;
import com.ticks.message.command.message.SearchMessagesCommand;
import com.ticks.message.command.message.SendChannelMessageCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiRoutes.CHANNEL_MESSAGES)
@Validated
@Tag(name = "Messages", description = "Channel message endpoints")
@SecurityRequirement(name = OpenApiConfig.USER_ID_SECURITY_SCHEME)
public class MessageController {

	private final SendChannelMessageCommand sendChannelMessageCommand;
	private final GetChannelMessagesCommand getChannelMessagesCommand;
	private final SearchMessagesCommand searchMessagesCommand;
	private final CreateReplyCommand createReplyCommand;
	private final GetThreadRepliesCommand getThreadRepliesCommand;
	private final EditMessageCommand editMessageCommand;
	private final DeleteMessageCommand deleteMessageCommand;

	public MessageController(
		SendChannelMessageCommand sendChannelMessageCommand,
		GetChannelMessagesCommand getChannelMessagesCommand,
		SearchMessagesCommand searchMessagesCommand,
		CreateReplyCommand createReplyCommand,
		GetThreadRepliesCommand getThreadRepliesCommand,
		EditMessageCommand editMessageCommand,
		DeleteMessageCommand deleteMessageCommand) {
		this.sendChannelMessageCommand = sendChannelMessageCommand;
		this.getChannelMessagesCommand = getChannelMessagesCommand;
		this.searchMessagesCommand = searchMessagesCommand;
		this.createReplyCommand = createReplyCommand;
		this.getThreadRepliesCommand = getThreadRepliesCommand;
		this.editMessageCommand = editMessageCommand;
		this.deleteMessageCommand = deleteMessageCommand;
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
	@Operation(summary = "Get messages from a channel, paginated by cursor")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Messages returned successfully")
	})
	public ResponseEntity<List<MessageResponseDto>> list(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@Parameter(description = "Return messages created before this timestamp") @RequestParam(required = false) LocalDateTime before,
		@Parameter(description = "Page size") @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
	) {
		return ResponseEntity.ok(getChannelMessagesCommand.execute(
                new GetChannelMessagesInput(channelId, userId, before, limit)));
	}

	@PatchMapping(ApiRoutes.MESSAGE_BY_ID)
	@Operation(summary = "Edit a message in a channel")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Message edited successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid input"),
		@ApiResponse(responseCode = "403", description = "Not the author of this message"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<MessageResponseDto> edit(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId,
		@Valid @RequestBody UpdateMessageRequestDto request
	) {
		return ResponseEntity.ok(
			editMessageCommand.execute(new EditMessageInput(channelId, messageId, userId, request)));
	}

	@DeleteMapping(ApiRoutes.MESSAGE_BY_ID)
	@Operation(summary = "Delete a message in a channel")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Message deleted successfully"),
		@ApiResponse(responseCode = "403", description = "Not the author of this message"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<MessageResponseDto> delete(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId
	) {
		return ResponseEntity.ok(
			deleteMessageCommand.execute(new DeleteMessageInput(channelId, messageId, userId)));
	}

	@GetMapping(ApiRoutes.MESSAGE_REPLIES)
	@Operation(summary = "Get replies in a thread")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Replies returned successfully"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<List<MessageResponseDto>> replies(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@Parameter(in = ParameterIn.PATH, description = "Parent message ID") @PathVariable UUID messageId
	) {
		return ResponseEntity.ok(getThreadRepliesCommand.execute(
			new GetThreadRepliesInput(channelId, messageId, userId)));
	}

	@PostMapping(ApiRoutes.MESSAGE_REPLIES)
	@Operation(summary = "Reply to a message in a thread")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Reply created successfully"),
		@ApiResponse(responseCode = "404", description = "Parent message not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this channel")
	})
	public ResponseEntity<MessageResponseDto> reply(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@Parameter(in = ParameterIn.PATH, description = "Parent message ID") @PathVariable UUID messageId,
		@Valid @RequestBody CreateMessageRequestDto request
	) {
		return ResponseEntity.status(HttpStatus.CREATED).body(
			createReplyCommand.execute(new CreateReplyInput(channelId, messageId, userId, request)));
	}

	@GetMapping(ApiRoutes.MESSAGES_SEARCH)
	@Operation(summary = "Search messages in a channel by text")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Search results returned"),
		@ApiResponse(responseCode = "400", description = "Query too short or invalid")
	})
	public ResponseEntity<Page<MessageResponseDto>> search(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Channel ID") @PathVariable UUID channelId,
		@NotBlank @Size(min = 2, message = "{validation.message.search.query_too_short}") @RequestParam String query,
		@RequestParam(required = false) LocalDate from,
		@RequestParam(required = false) LocalDate to,
		@RequestParam(required = false) String author,
		@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
	) {
		UUID authorId = "me".equalsIgnoreCase(author) ? userId : null;
		return ResponseEntity.ok(searchMessagesCommand.execute(
			new SearchMessagesInput(channelId, userId, query, from, to, authorId, pageable)));
	}
}
