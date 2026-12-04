package com.ticks.auth.exception;

public class DuplicateResourceException extends LocalizedException {

    public DuplicateResourceException(String message) {
        super(message);
    }

    public DuplicateResourceException(Throwable cause) {
        super(cause);
    }

    public DuplicateResourceException(String message, Throwable cause) {
        super(message, cause);
    }

    public DuplicateResourceException(String code, Object... args) {
        super(code, args);
    }
}
