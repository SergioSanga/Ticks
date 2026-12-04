package com.ticks.file.exception;

public class StorageException extends LocalizedException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(Throwable cause) {
        super(cause);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }

    public StorageException(String code, Object... args) {
        super(code, args);
    }
}
