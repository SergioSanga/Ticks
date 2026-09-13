package com.ticks.message.controller;


import com.ticks.message.command.input.AddReactionInput;
import com.ticks.message.command.input.CreateReplyInput;
import com.ticks.message.command.input.DeleteMessageInput;
import com.ticks.message.command.input.EditMessageInput;
import com.ticks.message.command.input.FollowThreadInput;
import com.ticks.message.command.input.GetFollowStatusInput;
import com.ticks.message.command.input.GetMessagesInput;
import com.ticks.message.command.input.GetMessageInput;
import com.ticks.message.command.input.GetThreadRepliesInput;
import com.ticks.message.command.input.ListReactionsInput;
import com.ticks.message.command.input.RemoveReactionInput;
import com.ticks.message.command.input.SearchMessagesInput;
import com.ticks.message.command.input.SendMessageInput;
import com.ticks.message.command.input.UnfollowThreadInput;
import com.ticks.message.command.message.AddReactionCommand;
import com.ticks.message.command.message.CreateReplyCommand;
import com.ticks.message.command.message.DeleteMessageCommand;
import com.ticks.message.command.message.EditMessageCommand;
import com.ticks.message.command.message.FollowThreadCommand;
import com.ticks.message.command.message.GetFollowStatusCommand;
import com.ticks.message.command.message.GetMessagesCommand;
import com.ticks.message.command.message.GetMessageCommand;
import com.ticks.message.command.message.GetThreadRepliesCommand;
import com.ticks.message.command.message.ListReactionsCommand;
import com.ticks.message.command.message.RemoveReactionCommand;
import com.ticks.message.command.message.SearchMessagesCommand;
import com.ticks.message.command.message.SendMessageCommand;
import com.ticks.message.command.message.UnfollowThreadCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.AddReactionRequestDto;
import com.ticks.message.dto.request.CreateMessageRequestDto;
import com.ticks.message.dto.request.UpdateMessageRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import com.ticks.message.dto.response.ReactionAggregateDto;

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

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.ConstraintViolationException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
@RequestMapping(ApiRoutes.CONVERSATION_MESSAGES)
@Validated
@Tag(name = "Messages", description = "Unified message endpoints, serving both channel and direct-message conversations")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class MessageController {

	private final SendMessageCommand sendMessageCommand;
	private final GetMessagesCommand getMessagesCommand;
	private final GetMessageCommand getMessageCommand;
	private final SearchMessagesCommand searchMessagesCommand;
	private final CreateReplyCommand createReplyCommand;
	private final GetThreadRepliesCommand getThreadRepliesCommand;
	private final EditMessageCommand editMessageCommand;
	private final DeleteMessageCommand deleteMessageCommand;
	private final FollowThreadCommand followThreadCommand;
	private final UnfollowThreadCommand unfollowThreadCommand;
	private final GetFollowStatusCommand getFollowStatusCommand;
	private final AddReactionCommand addReactionCommand;
	private final RemoveReactionCommand removeReactionCommand;
	private final ListReactionsCommand listReactionsCommand;

	public MessageController(
		SendMessageCommand sendMessageCommand,
		GetMessagesCommand getMessagesCommand,
		SearchMessagesCommand searchMessagesCommand,
		CreateReplyCommand createReplyCommand,
		GetThreadRepliesCommand getThreadRepliesCommand,
		EditMessageCommand editMessageCommand,
		DeleteMessageCommand deleteMessageCommand,
		FollowThreadCommand followThreadCommand,
		UnfollowThreadCommand unfollowThreadCommand,
		GetFollowStatusCommand getFollowStatusCommand,
		AddReactionCommand addReactionCommand,
		RemoveReactionCommand removeReactionCommand,
		ListReactionsCommand listReactionsCommand) {
		this(sendMessageCommand, getMessagesCommand, searchMessagesCommand, createReplyCommand,
			getThreadRepliesCommand, editMessageCommand, deleteMessageCommand, followThreadCommand,
			unfollowThreadCommand, getFollowStatusCommand, addReactionCommand, removeReactionCommand,
			listReactionsCommand, null);
	}

	@Autowired
	public MessageController(
		SendMessageCommand sendMessageCommand,
		GetMessagesCommand getMessagesCommand,
		SearchMessagesCommand searchMessagesCommand,
		CreateReplyCommand createReplyCommand,
		GetThreadRepliesCommand getThreadRepliesCommand,
		EditMessageCommand editMessageCommand,
		DeleteMessageCommand deleteMessageCommand,
		FollowThreadCommand followThreadCommand,
		UnfollowThreadCommand unfollowThreadCommand,
		GetFollowStatusCommand getFollowStatusCommand,
		AddReactionCommand addReactionCommand,
		RemoveReactionCommand removeReactionCommand,
		ListReactionsCommand listReactionsCommand,
		GetMessageCommand getMessageCommand) {
		this.sendMessageCommand = sendMessageCommand;
		this.getMessagesCommand = getMessagesCommand;
		this.getMessageCommand = getMessageCommand;
		this.searchMessagesCommand = searchMessagesCommand;
		this.createReplyCommand = createReplyCommand;
		this.getThreadRepliesCommand = getThreadRepliesCommand;
		this.editMessageCommand = editMessageCommand;
		this.deleteMessageCommand = deleteMessageCommand;
		this.followThreadCommand = followThreadCommand;
		this.unfollowThreadCommand = unfollowThreadCommand;
		this.getFollowStatusCommand = getFollowStatusCommand;
		this.addReactionCommand = addReactionCommand;
		this.removeReactionCommand = removeReactionCommand;
		this.listReactionsCommand = listReactionsCommand;
	}

	/**
	 * Constructor for backward compatibility with existing tests that instantiate controller with 10 args.
	 */
	public MessageController(
		SendMessageCommand sendMessageCommand,
		GetMessagesCommand getMessagesCommand,
		SearchMessagesCommand searchMessagesCommand,
		CreateReplyCommand createReplyCommand,
		GetThreadRepliesCommand getThreadRepliesCommand,
		EditMessageCommand editMessageCommand,
		DeleteMessageCommand deleteMessageCommand,
		FollowThreadCommand followThreadCommand,
		UnfollowThreadCommand unfollowThreadCommand,
		GetFollowStatusCommand getFollowStatusCommand) {
		this(sendMessageCommand, getMessagesCommand, searchMessagesCommand, createReplyCommand,
			getThreadRepliesCommand, editMessageCommand, deleteMessageCommand,
			followThreadCommand, unfollowThreadCommand, getFollowStatusCommand,
			null, null, null);
	}

	/**
	 * Legacy constructor for backward compatibility with existing tests that instantiate controller with 7 args.
	 * Delegates to full constructor with null follow commands (not used in those tests).
	 */
	@SuppressWarnings("unused")
	public MessageController(
		SendMessageCommand sendMessageCommand,
		GetMessagesCommand getMessagesCommand,
		SearchMessagesCommand searchMessagesCommand,
		CreateReplyCommand createReplyCommand,
		GetThreadRepliesCommand getThreadRepliesCommand,
		EditMessageCommand editMessageCommand,
		DeleteMessageCommand deleteMessageCommand) {
		this(sendMessageCommand, getMessagesCommand, searchMessagesCommand, createReplyCommand,
			getThreadRepliesCommand, editMessageCommand, deleteMessageCommand, null, null, null,
			null, null, null);
	}

	@PostMapping
	@Operation(summary = "Send a message to a conversation (channel or direct message)")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Message sent successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid input"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<MessageResponseDto> send(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Valid @RequestBody CreateMessageRequestDto request
	) {
		MessageResponseDto response = sendMessageCommand.execute(
                new SendMessageInput(conversationId, userId, request));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@GetMapping
	@Operation(summary = "Get messages from a conversation, paginated by cursor")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Messages returned successfully")
	})
	public ResponseEntity<List<MessageResponseDto>> list(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(description = "Return messages created before this timestamp") @RequestParam(required = false) LocalDateTime before,
		@Parameter(description = "Page size") @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
	) {
		return ResponseEntity.ok(getMessagesCommand.execute(
                new GetMessagesInput(conversationId, userId, before, limit)));
	}

	@GetMapping(ApiRoutes.MESSAGE_BY_ID)
	@Operation(summary = "Get a message by ID in a conversation")
	public ResponseEntity<MessageResponseDto> findById(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId
	) {
		return ResponseEntity.ok(getMessageCommand.execute(
			new GetMessageInput(conversationId, messageId, userId)));
	}

	@PatchMapping(ApiRoutes.MESSAGE_BY_ID)
	@Operation(summary = "Edit a message in a conversation")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Message edited successfully"),
		@ApiResponse(responseCode = "400", description = "Invalid input"),
		@ApiResponse(responseCode = "403", description = "Not the author of this message"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<MessageResponseDto> edit(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId,
		@Valid @RequestBody UpdateMessageRequestDto request
	) {
		return ResponseEntity.ok(
			editMessageCommand.execute(new EditMessageInput(conversationId, messageId, userId, request)));
	}

	@DeleteMapping(ApiRoutes.MESSAGE_BY_ID)
	@Operation(summary = "Delete a message in a conversation")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Message deleted successfully"),
		@ApiResponse(responseCode = "403", description = "Not the author of this message"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<MessageResponseDto> delete(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId
	) {
		return ResponseEntity.ok(
			deleteMessageCommand.execute(new DeleteMessageInput(conversationId, messageId, userId)));
	}

	@GetMapping(ApiRoutes.MESSAGE_REPLIES)
	@Operation(summary = "Get replies in a thread")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Replies returned successfully"),
		@ApiResponse(responseCode = "404", description = "Message not found")
	})
	public ResponseEntity<List<MessageResponseDto>> replies(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Parent message ID") @PathVariable UUID messageId
	) {
		return ResponseEntity.ok(getThreadRepliesCommand.execute(
			new GetThreadRepliesInput(conversationId, messageId, userId)));
	}

	@PostMapping(ApiRoutes.MESSAGE_REPLIES)
	@Operation(summary = "Reply to a message in a thread")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Reply created successfully"),
		@ApiResponse(responseCode = "404", description = "Parent message not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<MessageResponseDto> reply(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Parent message ID") @PathVariable UUID messageId,
		@Valid @RequestBody CreateMessageRequestDto request
	) {
		return ResponseEntity.status(HttpStatus.CREATED).body(
			createReplyCommand.execute(new CreateReplyInput(conversationId, messageId, userId, request)));
	}

	@PostMapping(ApiRoutes.THREAD_FOLLOW)
	@Operation(summary = "Follow a thread")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Thread followed successfully"),
		@ApiResponse(responseCode = "404", description = "Thread or conversation not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<Void> follow(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Thread message ID") @PathVariable UUID messageId
	) {
		followThreadCommand.execute(new FollowThreadInput(conversationId, messageId, userId));
		return ResponseEntity.ok().build();
	}

	@DeleteMapping(ApiRoutes.THREAD_FOLLOW)
	@Operation(summary = "Unfollow a thread")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Thread unfollowed successfully"),
		@ApiResponse(responseCode = "404", description = "Thread or conversation not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<Void> unfollow(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Thread message ID") @PathVariable UUID messageId
	) {
		unfollowThreadCommand.execute(new UnfollowThreadInput(conversationId, messageId, userId));
		return ResponseEntity.ok().build();
	}

	@GetMapping(ApiRoutes.THREAD_FOLLOW)
	@Operation(summary = "Get thread follow status")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Follow status returned successfully"),
		@ApiResponse(responseCode = "404", description = "Thread or conversation not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<Map<String, Boolean>> isFollowing(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Thread message ID") @PathVariable UUID messageId
	) {
		boolean following = getFollowStatusCommand.execute(new GetFollowStatusInput(conversationId, messageId, userId));
		return ResponseEntity.ok(Map.of("following", following));
	}

	@GetMapping(ApiRoutes.MESSAGES_SEARCH)
	@Operation(summary = "Search messages in a conversation by text")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Search results returned"),
		@ApiResponse(responseCode = "400", description = "Query too short or invalid")
	})
	public ResponseEntity<Page<MessageResponseDto>> search(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@RequestParam(value = "q", required = false) String q,
		@RequestParam(value = "query", required = false) String query,
		@RequestParam(required = false) LocalDate from,
		@RequestParam(required = false) LocalDate to,
		@RequestParam(required = false) String author,
		@PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
	) {
		String qValue = q != null ? q : query;
		if (qValue == null || qValue.trim().length() < 2) {
			throw new ConstraintViolationException("validation.message.search.query_too_short", java.util.Collections.emptySet());
		}
		String trimmed = qValue.trim();
		UUID authorId = "me".equalsIgnoreCase(author) ? userId : null;
		Pageable relevancePageable = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
		return ResponseEntity.ok(searchMessagesCommand.execute(
			new SearchMessagesInput(conversationId, userId, trimmed, from, to, authorId, relevancePageable)));
	}

	/**
	 * Overload for backward compatibility with legacy tests that call search with single query param.
	 * Delegates to main search method with q=null.
	 */
	public ResponseEntity<Page<MessageResponseDto>> search(
		UUID userId,
		UUID conversationId,
		String query,
		LocalDate from,
		LocalDate to,
		String author,
		Pageable pageable
	) {
		return search(userId, conversationId, null, query, from, to, author, pageable);
	}

	@PostMapping(ApiRoutes.MESSAGE_REACTIONS)
	@Operation(summary = "Add a reaction to a message")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "Reaction added successfully"),
		@ApiResponse(responseCode = "404", description = "Message or conversation not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<ReactionAggregateDto> addReaction(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId,
		@Valid @RequestBody AddReactionRequestDto request
	) {
		ReactionAggregateDto response = addReactionCommand.execute(
			new AddReactionInput(conversationId, messageId, userId, request.emoji()));
		return ResponseEntity.status(HttpStatus.CREATED).body(response);
	}

	@DeleteMapping(ApiRoutes.MESSAGE_REACTION_BY_EMOJI)
	@Operation(summary = "Remove a reaction from a message")
	@ApiResponses({
		@ApiResponse(responseCode = "204", description = "Reaction removed successfully"),
		@ApiResponse(responseCode = "404", description = "Message or reaction not found"),
		@ApiResponse(responseCode = "403", description = "Not the author of this reaction")
	})
	public ResponseEntity<Void> removeReaction(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId,
		@Parameter(in = ParameterIn.PATH, description = "Emoji") @PathVariable String emoji
	) {
		String decodedEmoji = URLDecoder.decode(emoji, StandardCharsets.UTF_8);
		removeReactionCommand.execute(new RemoveReactionInput(conversationId, messageId, userId, decodedEmoji));
		return ResponseEntity.noContent().build();
	}

	@GetMapping(ApiRoutes.MESSAGE_REACTIONS)
	@Operation(summary = "List reactions for a message")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "Reactions returned successfully"),
		@ApiResponse(responseCode = "404", description = "Message or conversation not found"),
		@ApiResponse(responseCode = "403", description = "Not a member of this conversation")
	})
	public ResponseEntity<List<ReactionAggregateDto>> listReactions(
		@Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
		@Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
		@Parameter(in = ParameterIn.PATH, description = "Message ID") @PathVariable UUID messageId
	) {
		List<ReactionAggregateDto> reactions = listReactionsCommand.execute(new ListReactionsInput(conversationId, messageId, userId));
		return ResponseEntity.ok(reactions);
	}
}
