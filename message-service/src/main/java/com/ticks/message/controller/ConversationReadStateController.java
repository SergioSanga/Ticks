package com.ticks.message.controller;

import com.ticks.message.command.input.GetUnreadCountsInput;
import com.ticks.message.command.input.GetUnreadStateInput;
import com.ticks.message.command.message.GetReadStateCommand;
import com.ticks.message.command.message.GetUnreadCountsCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.ConversationReadStateResponseDto;
import com.ticks.message.dto.response.ConversationUnreadCountDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.CONVERSATIONS)
@Tag(name = "Conversation Read State", description = "Read receipts and unread counts of conversations")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class ConversationReadStateController {

    private final GetReadStateCommand getReadStateCommand;
    private final GetUnreadCountsCommand getUnreadCountsCommand;

    public ConversationReadStateController(GetReadStateCommand getReadStateCommand,
                                           GetUnreadCountsCommand getUnreadCountsCommand) {
        this.getReadStateCommand = getReadStateCommand;
        this.getUnreadCountsCommand = getUnreadCountsCommand;
    }

    @GetMapping("/unread-counts")
    @Operation(summary = "Get the unread messages of every conversation of the user in the workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Unread counts returned, only conversations with unread messages")
    })
    public ResponseEntity<List<ConversationUnreadCountDto>> getUnreadCounts(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId
    ) {
        return ResponseEntity.ok(getUnreadCountsCommand.execute(new GetUnreadCountsInput(workspaceId, userId)));
    }

    @GetMapping("/{conversationId}/read-state")
    @Operation(summary = "Get how far every other member has read the conversation")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Read state returned"),
        @ApiResponse(responseCode = "403", description = "User cannot access the conversation"),
        @ApiResponse(responseCode = "404", description = "Conversation not found")
    })
    public ResponseEntity<ConversationReadStateResponseDto> getReadState(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @PathVariable UUID conversationId
    ) {
        return ResponseEntity.ok(getReadStateCommand.execute(
            new GetUnreadStateInput(workspaceId, userId, conversationId)));
    }
}
