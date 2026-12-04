package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "AI-generated answer based on workspace messages")
public record AiAnswerResponseDto(
    @Schema(description = "Generated answer")
    String answer,
    @Schema(description = "Ids of the messages used as context")
    List<UUID> sourceIds
) {}
