package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record ReactionAggregateDto(
    @Schema(description = "Emoji character")
    String emoji,

    @Schema(description = "Number of users who reacted with this emoji")
    long count,

    @Schema(description = "Whether current user reacted with this emoji")
    boolean reacted
) {}
