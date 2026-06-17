package com.ticks.auth.exception;

public class NotFoundException extends LocalizedException {

    public NotFoundException(String message) {
        super(message);
    }

    public NotFoundException(Throwable cause) {
        super(cause);
    }

    public NotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public NotFoundException(String code, Object... args) {
        super(code, args);
    }
}
