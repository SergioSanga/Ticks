package com.ticks.file.exception;

public class ForbiddenException extends LocalizedException {

    public ForbiddenException(String message) {
        super(message);
    }

    public ForbiddenException(Throwable cause) {
        super(cause);
    }

    public ForbiddenException(String message, Throwable cause) {
        super(message, cause);
    }

    public ForbiddenException(String code, Object... args) {
        super(code, args);
    }
}
