package com.ticks.message.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddReactionRequestDto(
    @Schema(description = "Emoji reaction", example = "👍")
    @NotBlank
    @Size(max = 50)
    String emoji
) {}
