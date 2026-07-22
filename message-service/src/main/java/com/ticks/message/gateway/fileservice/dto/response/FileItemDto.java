package com.ticks.message.gateway.fileservice.dto.response;

import java.util.UUID;

public record FileItemDto(
    UUID id,
    UUID workspaceId,
    String name,
    String mimeType,
    Long fileSize
) {}
