package com.ticks.file.command.input;

import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public record UploadFileInput(
        UUID workspaceId,
        UUID userId,
        MultipartFile file,
        UUID parentId
) {}
