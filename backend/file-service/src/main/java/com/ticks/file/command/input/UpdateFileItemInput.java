package com.ticks.file.command.input;

import com.ticks.file.dto.request.UpdateFileItemRequest;

import java.util.UUID;

public record UpdateFileItemInput(
        UUID id,
        UUID userId,
        UpdateFileItemRequest request
) {}
