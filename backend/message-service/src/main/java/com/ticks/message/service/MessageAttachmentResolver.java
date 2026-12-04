package com.ticks.message.service;

import com.ticks.message.exception.ForbiddenException;
import com.ticks.message.exception.NotFoundException;
import com.ticks.message.gateway.fileservice.FileServiceClient;
import com.ticks.message.gateway.fileservice.dto.response.FileItemDto;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MessageAttachmentResolver {

    private final FileServiceClient fileServiceClient;

    public MessageAttachmentResolver(FileServiceClient fileServiceClient) {
        this.fileServiceClient = fileServiceClient;
    }

    public List<FileItemDto> resolve(UUID workspaceId, List<UUID> fileItemIds) {
        if (fileItemIds == null || fileItemIds.isEmpty()) {
            return List.of();
        }

        Map<UUID, FileItemDto> files = fileServiceClient.getFilesBatch(fileItemIds);

        return fileItemIds.stream()
                .map(fileItemId -> resolveOne(workspaceId, files, fileItemId))
                .toList();
    }

    private FileItemDto resolveOne(UUID workspaceId, Map<UUID, FileItemDto> files, UUID fileItemId) {
        FileItemDto file = files.get(fileItemId);
        if (file == null) {
            throw new NotFoundException("error.file.notFound", fileItemId);
        }
        if (!workspaceId.equals(file.workspaceId())) {
            throw new ForbiddenException("error.file.notInWorkspace", fileItemId);
        }
        return file;
    }
}
