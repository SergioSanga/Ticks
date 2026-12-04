package com.ticks.message.controller;

import com.ticks.message.enums.SummaryMode;
import org.springframework.web.bind.annotation.RequestParam;
import com.ticks.message.command.input.GetUnreadStateInput;
import com.ticks.message.command.input.MarkConversationReadInput;
import com.ticks.message.command.input.SummarizeUnreadInput;
import com.ticks.message.command.message.GetUnreadStateCommand;
import com.ticks.message.command.message.MarkConversationReadCommand;
import com.ticks.message.command.message.SummarizeUnreadCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.UnreadStateResponseDto;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.CONVERSATIONS)
@Tag(name = "Conversation unread", description = "Unread state and read marking for conversations")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class ConversationUnreadController {

    private final GetUnreadStateCommand getUnreadStateCommand;
    private final MarkConversationReadCommand markConversationReadCommand;
    private final SummarizeUnreadCommand summarizeUnreadCommand;

    public ConversationUnreadController(GetUnreadStateCommand getUnreadStateCommand,
                                        MarkConversationReadCommand markConversationReadCommand,
                                        SummarizeUnreadCommand summarizeUnreadCommand) {
        this.getUnreadStateCommand = getUnreadStateCommand;
        this.markConversationReadCommand = markConversationReadCommand;
        this.summarizeUnreadCommand = summarizeUnreadCommand;
    }

    @GetMapping("/{conversationId}/unread")
    @Operation(summary = "Get the unread state of a conversation for the current user")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Unread state returned"),
        @ApiResponse(responseCode = "403", description = "User is not a member of the conversation"),
        @ApiResponse(responseCode = "404", description = "Conversation not found")
    })
    public ResponseEntity<UnreadStateResponseDto> getUnreadState(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @PathVariable UUID conversationId
    ) {
        return ResponseEntity.ok(
            getUnreadStateCommand.execute(new GetUnreadStateInput(workspaceId, userId, conversationId)));
    }

    @PostMapping("/{conversationId}/read")
    @Operation(summary = "Mark a conversation as read for the current user")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Conversation marked as read"),
        @ApiResponse(responseCode = "403", description = "User is not a member of the conversation"),
        @ApiResponse(responseCode = "404", description = "Conversation not found")
    })
    public ResponseEntity<Void> markConversationRead(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @PathVariable UUID conversationId
    ) {
        markConversationReadCommand.execute(new MarkConversationReadInput(workspaceId, userId, conversationId));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{conversationId}/unread-summary")
    @Operation(summary = "Summarize the unread messages of a conversation with AI. Never marks the conversation as read.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Summary generated"),
        @ApiResponse(responseCode = "400", description = "Fewer than 2 unread messages"),
        @ApiResponse(responseCode = "502", description = "AI service unavailable, timeout or invalid response")
    })
    public ResponseEntity<UnreadSummaryResponseDto> summarizeUnread(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @PathVariable UUID conversationId,
        @RequestParam(defaultValue = "BASIC") SummaryMode mode
    ) {
        return ResponseEntity.ok(
            summarizeUnreadCommand.execute(new SummarizeUnreadInput(workspaceId, userId, conversationId, mode)));
    }

    public ResponseEntity<UnreadSummaryResponseDto> summarizeUnread(UUID workspaceId, UUID userId, UUID conversationId) {
        return summarizeUnread(workspaceId, userId, conversationId, SummaryMode.BASIC);
    }
}
