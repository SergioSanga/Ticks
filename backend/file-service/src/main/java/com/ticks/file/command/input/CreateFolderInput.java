package com.ticks.file.command.input;

import com.ticks.file.dto.request.CreateFolderRequest;

import java.util.UUID;

public record CreateFolderInput(
        UUID workspaceId,
        UUID userId,
        CreateFolderRequest request
) {}
