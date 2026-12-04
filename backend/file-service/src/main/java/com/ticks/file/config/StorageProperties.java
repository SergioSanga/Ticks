package com.ticks.file.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "application.storage.s3")
public record StorageProperties(
        String endpoint,
        String bucketName,
        String region,
        String accessKey,
        String secretKey,
        long presignedUrlExpirationMinutes,
        String publicEndpoint
) {}
