package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.UUID;

@Schema(description = "File shared in a conversation")
public record ConversationFileResponseDto(

    @Schema(description = "ID of the file in file-service")
    UUID fileItemId,

    @Schema(description = "Original file name", example = "photo.jpg")
    String fileName,

    @Schema(description = "MIME type", example = "image/jpeg")
    String mimeType,

    @Schema(description = "File size in bytes", example = "204800")
    Long fileSize,

    @Schema(description = "ID of the message the file was attached to")
    UUID messageId,

    @Schema(description = "ID of the user who shared the file")
    UUID userId,

    @Schema(description = "When the file was shared")
    LocalDateTime sharedAt
) {}
