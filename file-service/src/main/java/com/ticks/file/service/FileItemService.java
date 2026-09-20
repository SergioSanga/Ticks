package com.ticks.file.service;

import com.ticks.file.dto.request.CreateFolderRequest;
import com.ticks.file.dto.request.UpdateFileItemRequest;
import com.ticks.file.dto.response.FileItemResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface FileItemService {

    FileItemResponse upload(UUID workspaceId, UUID userId, MultipartFile file, UUID parentId);

    FileItemResponse createFolder(UUID workspaceId, UUID userId, CreateFolderRequest request);

    FileItemResponse getById(UUID id);

    StoredObject loadContent(UUID id);

    String getDownloadUrl(UUID id);

    List<FileItemResponse> listByWorkspace(UUID workspaceId);

    List<FileItemResponse> listByParent(UUID parentId);

    List<FileItemResponse> getByIds(List<UUID> ids);

    FileItemResponse update(UUID id, UUID userId, UpdateFileItemRequest request);

    void softDelete(UUID id, UUID userId);
}
