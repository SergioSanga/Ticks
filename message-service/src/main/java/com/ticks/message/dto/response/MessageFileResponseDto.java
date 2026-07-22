package com.ticks.message.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

public record MessageFileResponseDto(
    @Schema(description = "ID of the file in file-service")
    UUID fileItemId,

    @Schema(description = "Original file name", example = "photo.jpg")
    String fileName,

    @Schema(description = "MIME type", example = "image/jpeg")
    String mimeType,

    @Schema(description = "File size in bytes", example = "204800")
    Long fileSize,

    @Schema(description = "Attachment order within the message")
    Integer orderIndex
) {}
