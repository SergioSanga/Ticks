package com.ticks.message.dto.request;

import com.ticks.message.constants.MessageTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateMessageRequestDto(
    @Schema(description = "Message content", example = "Hello everyone!")
    @NotBlank
    @Size(max = 4000)
    String content,

    @Schema(description = "Message type", example = "TEXT")
    MessageTypeEnum messageType,

    @Schema(description = "Parent message ID (for replies)")
    UUID parentId,

    @Schema(description = "IDs of files already uploaded to file-service to attach to this message")
    @Size(max = 10)
    List<UUID> fileItemIds
) {}
