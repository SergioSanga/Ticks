package com.ticks.message.controller;

import com.ticks.message.command.input.SearchMessagesWithAiInput;
import com.ticks.message.command.input.SearchMessagesInWorkspaceInput;
import com.ticks.message.command.message.SearchMessagesWithAiCommand;
import com.ticks.message.command.message.SearchMessagesInWorkspaceCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.AiSearchRequestDto;
import com.ticks.message.dto.response.MessageResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Collections;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.API_V1 + "/messages")
@Tag(name = "Message Search", description = "Workspace-scoped message search across the user's conversations")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class MessageSearchController {

    private static final int DEFAULT_AI_SEARCH_SIZE = 20;
    private static final int MAX_AI_SEARCH_SIZE = 50;

    private final SearchMessagesInWorkspaceCommand searchMessagesInWorkspaceCommand;
    private final SearchMessagesWithAiCommand searchMessagesWithAiCommand;

    public MessageSearchController(SearchMessagesInWorkspaceCommand searchMessagesInWorkspaceCommand,
                                   SearchMessagesWithAiCommand searchMessagesWithAiCommand) {
        this.searchMessagesInWorkspaceCommand = searchMessagesInWorkspaceCommand;
        this.searchMessagesWithAiCommand = searchMessagesWithAiCommand;
    }

    @GetMapping("/search")
    @Operation(summary = "Search messages across the user's conversations in a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Search results returned"),
        @ApiResponse(responseCode = "400", description = "Query too short or invalid")
    })
    public ResponseEntity<Page<MessageResponseDto>> searchInWorkspace(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @RequestParam(value = "q", required = false) String q,
        @RequestParam(value = "query", required = false) String query,
        @RequestParam(required = false) UUID channel,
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
        return ResponseEntity.ok(searchMessagesInWorkspaceCommand.execute(
            new SearchMessagesInWorkspaceInput(workspaceId, userId, trimmed, channel, from, to, authorId, relevancePageable)));
    }

    @PostMapping("/search/ai")
    @Operation(summary = "Semantic AI-powered search across the user's conversations in a workspace")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Search results returned"),
        @ApiResponse(responseCode = "400", description = "Query too short or invalid"),
        @ApiResponse(responseCode = "502", description = "AI service unavailable")
    })
    public ResponseEntity<Page<MessageResponseDto>> searchInWorkspaceWithAi(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @RequestBody AiSearchRequestDto request
    ) {
        String trimmed = request.query() == null ? "" : request.query().trim();
        if (trimmed.length() < 2) {
            throw new ConstraintViolationException("validation.message.search.query_too_short", Collections.emptySet());
        }
        UUID authorId = "me".equalsIgnoreCase(request.author()) ? userId : null;
        int topK = request.topK() != null
            ? Math.min(Math.max(request.topK(), 1), MAX_AI_SEARCH_SIZE)
            : DEFAULT_AI_SEARCH_SIZE;
        return ResponseEntity.ok(searchMessagesWithAiCommand.execute(
            new SearchMessagesWithAiInput(workspaceId, userId, trimmed, request.channel(),
                request.from(), request.to(), authorId, topK)));
    }
}