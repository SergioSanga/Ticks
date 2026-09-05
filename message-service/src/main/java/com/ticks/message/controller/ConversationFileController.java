package com.ticks.message.controller;

import com.ticks.message.command.input.GetConversationFilesInput;
import com.ticks.message.command.message.GetConversationFilesCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.response.ConversationFileResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.CONVERSATION_FILES)
@Validated
@Tag(name = "Conversation files", description = "Files shared in a conversation")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class ConversationFileController {

    private final GetConversationFilesCommand getConversationFilesCommand;

    public ConversationFileController(GetConversationFilesCommand getConversationFilesCommand) {
        this.getConversationFilesCommand = getConversationFilesCommand;
    }

    @GetMapping
    @Operation(summary = "List files shared in a conversation, newest first")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Files returned successfully"),
        @ApiResponse(responseCode = "404", description = "Conversation not found")
    })
    public ResponseEntity<List<ConversationFileResponseDto>> list(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @Parameter(in = ParameterIn.PATH, description = "Conversation ID") @PathVariable UUID conversationId,
        @Parameter(description = "Page size") @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
    ) {
        return ResponseEntity.ok(getConversationFilesCommand.execute(
                new GetConversationFilesInput(conversationId, userId, limit)));
    }
}
