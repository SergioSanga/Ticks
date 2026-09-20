package com.ticks.file.service.impl;

import com.ticks.file.config.StorageProperties;
import com.ticks.file.exception.StorageException;
import com.ticks.file.service.StoredObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StorageServiceImplTest {

    @Mock
    private S3Client s3Client;

    @Mock
    private S3Presigner s3Presigner;

    private StorageServiceImpl storageService;

    @BeforeEach
    void setUp() {
        StorageProperties props = new StorageProperties("http://minio:9000", "ticks-files",
                "us-east-1", "test-access", "test-secret", 60, "http://localhost:9000");
        storageService = new StorageServiceImpl(s3Client, s3Presigner, props);
    }

    @Test
    void returnsObjectWithResponseContentTypeAndLength() throws Exception {
        GetObjectResponse response = GetObjectResponse.builder()
                .contentType("image/png")
                .contentLength(5L)
                .build();
        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenReturn(stream(response, "hello"));

        StoredObject object = storageService.getObject("uploads/photo.png");

        assertThat(object.fileName()).isNull();
        assertThat(object.contentType()).isEqualTo("image/png");
        assertThat(object.contentLength()).isEqualTo(5L);
        assertThat(object.inputStream()).isInstanceOf(InputStream.class);
    }

    @Test
    void defaultsToOctetStreamWhenContentTypeMissing() throws Exception {
        GetObjectResponse response = GetObjectResponse.builder()
                .contentLength(0L)
                .build();
        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenReturn(stream(response, ""));

        StoredObject object = storageService.getObject("uploads/file.bin");

        assertThat(object.contentType()).isEqualTo("application/octet-stream");
        assertThat(object.contentLength()).isZero();
    }

    @Test
    void wrapsSdkErrorsInStorageException() {
        when(s3Client.getObject(any(GetObjectRequest.class)))
                .thenThrow(SdkException.builder().message("boom").build());

        assertThatThrownBy(() -> storageService.getObject("uploads/lost.bin"))
                .isInstanceOf(StorageException.class)
                .hasMessage("error.storage.retrieve_failed");
    }

    private ResponseInputStream<GetObjectResponse> stream(GetObjectResponse response, String content) {
        ByteArrayInputStream in = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        return new ResponseInputStream<>(response, in);
    }
}