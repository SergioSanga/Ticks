package com.ticks.file.service.impl;

import com.ticks.file.config.StorageProperties;
import com.ticks.file.exception.StorageException;
import com.ticks.file.service.StorageService;
import org.springframework.stereotype.Service;
import com.ticks.file.service.StoredObject;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    public StoredObject getObject(String key) {
        try {
            GetObjectRequest request = GetObjectRequest.builder()
                    .bucket(props.bucketName())
                    .key(key)
                    .build();
            ResponseInputStream<GetObjectResponse> stream = s3Client.getObject(request);
            GetObjectResponse response = stream.response();
            String contentType = response.contentType() != null
                    ? response.contentType() : "application/octet-stream";
            return new StoredObject(null, contentType, response.contentLength(), stream);
        } catch (SdkException e) {
            throw new StorageException("error.storage.retrieve_failed", e);
        }
    }

    @Override
    public String generatePresignedUrl(String key, Duration expiration) {
        return presign(key, expiration, null);
    }

    @Override
    public String generateDownloadUrl(String key, Duration expiration, String fileName) {
        return presign(key, expiration, contentDisposition(fileName));
    }

    private String presign(String key, Duration expiration, String contentDisposition) {
        try {
            GetObjectRequest.Builder getRequest = GetObjectRequest.builder()
                    .bucket(props.bucketName())
                    .key(key);
            if (contentDisposition != null) {
                getRequest.responseContentDisposition(contentDisposition);
            }
            return s3Presigner.presignGetObject(r -> r
                    .signatureDuration(expiration)
                    .getObjectRequest(getRequest.build()))
                    .url()
                    .toString();
        } catch (SdkException e) {
            throw new StorageException("error.storage.presign_failed", e);
        }
    }

    private String contentDisposition(String fileName) {
        String fallback = fileName.replaceAll("[^A-Za-z0-9._-]", "_");
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded;
    }
}
