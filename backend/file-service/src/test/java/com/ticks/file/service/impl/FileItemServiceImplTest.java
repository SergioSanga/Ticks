package com.ticks.file.service.impl;

import com.ticks.file.config.StorageProperties;
import com.ticks.file.entity.FileItemEntity;
import com.ticks.file.enums.FileTypeEnum;
import com.ticks.file.exception.NotFoundException;
import com.ticks.file.gateway.messageservice.MessageServiceClient;
import com.ticks.file.mapper.FileItemMapper;
import com.ticks.file.repository.FileItemRepository;
import com.ticks.file.service.StorageService;
import com.ticks.file.service.StoredObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FileItemServiceImplTest {

    @Mock
    private FileItemRepository fileItemRepository;

    @Mock
    private FileItemMapper fileItemMapper;

    @Mock
    private StorageService storageService;

    @Mock
    private MessageServiceClient messageServiceClient;

    private StorageProperties storageProperties;
    private FileItemServiceImpl fileItemService;

    @BeforeEach
    void setUp() {
        storageProperties = new StorageProperties(
                "http://minio:9000", "ticks-files", "us-east-1",
                "test-access", "test-secret", 60, "http://localhost:9000");
        fileItemService = new FileItemServiceImpl(fileItemRepository, fileItemMapper,
                storageService, storageProperties, messageServiceClient);
    }

    @Test
    void loadContentStreamsStoredObjectWithOriginalName() {
        UUID id = UUID.randomUUID();
        FileItemEntity entity = fileEntity(id, "photo.png");
        entity.attachContent(5L, "image/png", "uploads/photo.png");
        when(fileItemRepository.findById(id)).thenReturn(Optional.of(entity));
        StoredObject stored = new StoredObject(null, "image/png", 5,
                new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)));
        when(storageService.getObject(any(String.class))).thenReturn(stored);

        StoredObject result = fileItemService.loadContent(id);

        assertThat(result.fileName()).isEqualTo("photo.png");
        assertThat(result.contentType()).isEqualTo("image/png");
        assertThat(result.contentLength()).isEqualTo(5L);
        assertThat(result.inputStream()).isInstanceOf(InputStream.class);
        verify(storageService).getObject("uploads/photo.png");
    }

    @Test
    void loadContentThrowsWhenEntityNotFound() {
        UUID id = UUID.randomUUID();
        when(fileItemRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> fileItemService.loadContent(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.file.not_found");
    }

    @Test
    void loadContentThrowsWhenEntityIsFolder() {
        UUID id = UUID.randomUUID();
        FileItemEntity entity = new FileItemEntity(UUID.randomUUID(), FileTypeEnum.FOLDER, "docs", UUID.randomUUID(), null);
        when(fileItemRepository.findById(id)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> fileItemService.loadContent(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.file.not_downloadable");
    }

    @Test
    void loadContentThrowsWhenStoragePathMissing() {
        UUID id = UUID.randomUUID();
        FileItemEntity entity = fileEntity(id, "file.txt");
        when(fileItemRepository.findById(id)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> fileItemService.loadContent(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.file.not_downloadable");
    }

    @Test
    void loadContentThrowsWhenContentWasDeleted() {
        UUID id = UUID.randomUUID();
        FileItemEntity entity = fileEntity(id, "file.txt");
        entity.attachContent(4L, "text/plain", "uploads/file.txt");
        entity.markContentDeleted();
        when(fileItemRepository.findById(id)).thenReturn(Optional.of(entity));

        assertThatThrownBy(() -> fileItemService.loadContent(id))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("error.file.not_downloadable");
    }

    private FileItemEntity fileEntity(UUID id, String name) {
        return new FileItemEntity(id, FileTypeEnum.FILE, name, UUID.randomUUID(), null);
    }
}