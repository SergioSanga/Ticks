package com.ticks.file.service;

import java.io.InputStream;
import java.time.Duration;

public interface StorageService {

    String upload(String key, InputStream content, String contentType, long size);

    void delete(String key);

    String generatePresignedUrl(String key, Duration expiration);

    String generateDownloadUrl(String key, Duration expiration, String fileName);
}
