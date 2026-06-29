package com.ticks.file.service.impl;

import com.ticks.file.config.StorageProperties;
import com.ticks.file.exception.StorageException;
import com.ticks.file.service.StorageService;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.io.InputStream;
import java.time.Duration;

@Service
public class StorageServiceImpl implements StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final StorageProperties props;

    public StorageServiceImpl(S3Client s3Client, S3Presigner s3Presigner, StorageProperties props) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.props = props;
    }

    @Override
    public String upload(String key, InputStream content, String contentType, long size) {
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(props.bucketName())
                    .key(key)
                    .contentType(contentType)
                    .contentLength(size)
                    .build();
            s3Client.putObject(request, RequestBody.fromInputStream(content, size));
            return key;
        } catch (SdkException e) {
            throw new StorageException("error.storage.upload_failed", e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            DeleteObjectRequest request = DeleteObjectRequest.builder()
                    .bucket(props.bucketName())
                    .key(key)
                    .build();
            s3Client.deleteObject(request);
        } catch (SdkException e) {
            throw new StorageException("error.storage.delete_failed", e);
        }
    }

    @Override
    public String generatePresignedUrl(String key, Duration expiration) {
        try {
            GetObjectRequest getRequest = GetObjectRequest.builder()
                    .bucket(props.bucketName())
                    .key(key)
                    .build();
            return s3Presigner.presignGetObject(r -> r
                    .signatureDuration(expiration)
                    .getObjectRequest(getRequest))
                    .url()
                    .toString();
        } catch (SdkException e) {
            throw new StorageException("error.storage.presign_failed", e);
        }
    }
}
