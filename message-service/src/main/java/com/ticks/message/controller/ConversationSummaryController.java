package com.ticks.message.controller;

import com.ticks.message.command.input.SummarizeUnreadInput;
import com.ticks.message.command.message.SummarizeConversationCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.UnreadSummaryResponseDto;
import com.ticks.message.enums.SummaryMode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.CONVERSATIONS)
@Tag(name = "Conversation Summary", description = "AI summary of the latest messages of a conversation")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class ConversationSummaryController {

    private final SummarizeConversationCommand summarizeConversationCommand;

    public ConversationSummaryController(SummarizeConversationCommand summarizeConversationCommand) {
        this.summarizeConversationCommand = summarizeConversationCommand;
    }

    @PostMapping("/{conversationId}/summary")
    @Operation(summary = "Summarize the latest messages of a conversation, read or unread")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Summary generated"),
        @ApiResponse(responseCode = "400", description = "Fewer than 2 messages with text"),
        @ApiResponse(responseCode = "502", description = "AI service unavailable, timeout or invalid response")
    })
    public ResponseEntity<UnreadSummaryResponseDto> summarize(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @PathVariable UUID conversationId,
        @RequestParam(defaultValue = "BASIC") SummaryMode mode
    ) {
        return ResponseEntity.ok(summarizeConversationCommand.execute(
            new SummarizeUnreadInput(workspaceId, userId, conversationId, mode)));
    }
}
