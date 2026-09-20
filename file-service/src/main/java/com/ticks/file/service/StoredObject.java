package com.ticks.file.service;

import java.io.InputStream;

public record StoredObject(String fileName, String contentType, long contentLength, InputStream inputStream) {

    public StoredObject withFileName(String name) {
        return new StoredObject(name, contentType, contentLength, inputStream);
    }
}