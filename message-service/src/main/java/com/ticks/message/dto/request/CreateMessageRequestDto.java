package com.ticks.message.dto.request;

import com.ticks.message.constants.MessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateMessageRequestDto(
    @Schema(description = "Message content", example = "Hello everyone!")
    @NotBlank
    @Size(max = 4000)
    String content,

    @Schema(description = "Message type", example = "TEXT")
    MessageTypeEnum messageType,

    @Schema(description = "Parent message ID (for replies)")
    UUID parentId
) {}
