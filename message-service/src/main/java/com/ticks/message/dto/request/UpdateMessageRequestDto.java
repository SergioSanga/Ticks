package com.ticks.message.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateMessageRequestDto(
    @Schema(description = "New message content", example = "Hello everyone, edited!")
    @NotBlank
    @Size(max = 4000)
    String content
) {}
