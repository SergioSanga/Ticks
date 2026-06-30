package com.ticks.message.dto.request;

import com.ticks.message.constants.MessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDmMessageRequestDto(
    @Schema(description = "Message content", example = "Hey, how are you?")
    @NotBlank
    @Size(max = 4000)
    String content,

    @Schema(description = "Message type", example = "TEXT")
    MessageTypeEnum messageType
) {}
