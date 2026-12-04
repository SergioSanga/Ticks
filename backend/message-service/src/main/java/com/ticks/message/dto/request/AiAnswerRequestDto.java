package com.ticks.message.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Schema(description = "Question answered by AI using the given search results as context")
public record AiAnswerRequestDto(
    @Schema(description = "Question in natural language", example = "¿Qué decidimos sobre el login con Google?")
    String question,
    @Schema(description = "Ids of the messages to use as context, most relevant first")
    List<UUID> messageIds,
    @Schema(description = "Display name of each author, keyed by user id")
    Map<UUID, String> authors
) {}
