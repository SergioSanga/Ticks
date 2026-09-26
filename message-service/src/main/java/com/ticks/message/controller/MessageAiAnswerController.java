package com.ticks.message.controller;

import com.ticks.message.command.input.AnswerWithAiInput;
import com.ticks.message.command.message.AnswerWithAiCommand;
import com.ticks.message.config.OpenApiConfig;
import com.ticks.message.constants.ApiRoutes;
import com.ticks.message.constants.SecurityConstants;
import com.ticks.message.dto.request.AiAnswerRequestDto;
import com.ticks.message.dto.response.AiAnswerResponseDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiRoutes.API_V1 + "/messages")
@Tag(name = "Message Search", description = "Workspace-scoped message search across the user's conversations")
@SecurityRequirement(name = OpenApiConfig.BEARER_SECURITY_SCHEME)
public class MessageAiAnswerController {

    private final AnswerWithAiCommand answerWithAiCommand;

    public MessageAiAnswerController(AnswerWithAiCommand answerWithAiCommand) {
        this.answerWithAiCommand = answerWithAiCommand;
    }

    @PostMapping("/search/ai/answer")
    @Operation(summary = "Answer a question with the advanced AI model using the given messages as context")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Answer generated"),
        @ApiResponse(responseCode = "400", description = "Invalid question or no usable messages"),
        @ApiResponse(responseCode = "502", description = "AI service unavailable")
    })
    public ResponseEntity<AiAnswerResponseDto> answer(
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.WORKSPACE_ID_HEADER) UUID workspaceId,
        @Parameter(hidden = true) @RequestHeader(SecurityConstants.USER_ID_HEADER) UUID userId,
        @RequestBody AiAnswerRequestDto request
    ) {
        return ResponseEntity.ok(answerWithAiCommand.execute(new AnswerWithAiInput(
            workspaceId, userId, request.question(), request.messageIds(), request.authors())));
    }
}
