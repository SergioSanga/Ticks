package com.ticks.file.service.impl;

import com.ticks.file.config.StorageProperties;
import com.ticks.file.dto.request.CreateFolderRequest;
import com.ticks.file.dto.request.UpdateFileItemRequest;
import com.ticks.file.dto.response.FileItemResponse;
import com.ticks.file.entity.FileItemEntity;
import com.ticks.file.enums.FileTypeEnum;
import com.ticks.file.exception.NotFoundException;
import com.ticks.file.mapper.FileItemMapper;
import com.ticks.file.repository.FileItemRepository;
import com.ticks.file.service.FileItemService;
import com.ticks.file.service.StorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class FileItemServiceImpl implements FileItemService {

    private final FileItemRepository fileItemRepository;
    private final FileItemMapper fileItemMapper;
    private final StorageService storageService;
    private final StorageProperties storageProperties;

    public FileItemServiceImpl(FileItemRepository fileItemRepository,
                               FileItemMapper fileItemMapper,
                               StorageService storageService,
                               StorageProperties storageProperties) {
        this.fileItemRepository = fileItemRepository;
        this.fileItemMapper = fileItemMapper;
        this.storageService = storageService;
        this.storageProperties = storageProperties;
    }

    @Override
    public FileItemResponse upload(UUID workspaceId, UUID userId, MultipartFile file, UUID parentId) {
        try {
            FileItemEntity parent = parentId != null
                    ? fileItemRepository.findById(parentId).orElseThrow(() -> new NotFoundException("error.file.not_found", parentId))
                    : null;

            String key = workspaceId + "/" + UUID.randomUUID() + "_" + file.getOriginalFilename();
            storageService.upload(key, file.getInputStream(), file.getContentType(), file.getSize());
            String url = storageService.generatePresignedUrl(key, Duration.ofMinutes(storageProperties.presignedUrlExpirationMinutes()));

            FileItemEntity entity = new FileItemEntity(workspaceId, FileTypeEnum.FILE, file.getOriginalFilename(), userId, parent);
            entity.attachContent(file.getSize(), file.getContentType(), key, url);
            return fileItemMapper.toResponse(fileItemRepository.save(entity));
        } catch (IOException e) {
            throw new com.ticks.file.exception.StorageException("error.storage.upload_failed", e);
        }
    }

    @Override
    public FileItemResponse createFolder(UUID workspaceId, UUID userId, CreateFolderRequest request) {
        FileItemEntity parent = request.parentId() != null
                ? fileItemRepository.findById(request.parentId()).orElseThrow(() -> new NotFoundException("error.file.not_found", request.parentId()))
                : null;

        FileItemEntity entity = new FileItemEntity(workspaceId, FileTypeEnum.FOLDER, request.name(), userId, parent);
        entity.updateAppearance(request.color(), request.icon());
        return fileItemMapper.toResponse(fileItemRepository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public FileItemResponse getById(UUID id) {
        FileItemEntity entity = fileItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.file.not_found", id));
        return fileItemMapper.toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileItemResponse> listByWorkspace(UUID workspaceId) {
        return fileItemMapper.toResponseList(fileItemRepository.findByWorkspaceId(workspaceId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FileItemResponse> listByParent(UUID parentId) {
        return fileItemMapper.toResponseList(fileItemRepository.findByParentId(parentId));
    }

    @Override
    public FileItemResponse update(UUID id, UUID userId, UpdateFileItemRequest request) {
        FileItemEntity entity = fileItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.file.not_found", id));

        if (request.name() != null) entity.rename(request.name());
        if (request.color() != null || request.icon() != null) entity.updateAppearance(request.color(), request.icon());
        if (Boolean.TRUE.equals(request.favorite())) entity.markFavorite();
        else if (Boolean.FALSE.equals(request.favorite())) entity.unmarkFavorite();

        return fileItemMapper.toResponse(fileItemRepository.save(entity));
    }

    @Override
    public void softDelete(UUID id, UUID userId) {
        FileItemEntity entity = fileItemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("error.file.not_found", id));
        entity.delete();
        fileItemRepository.save(entity);
    }
}
