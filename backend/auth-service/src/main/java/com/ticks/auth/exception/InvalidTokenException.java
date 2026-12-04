package com.ticks.auth.exception;

public class InvalidTokenException extends LocalizedException {

    public InvalidTokenException(String message) {
        super(message);
    }

    public InvalidTokenException(Throwable cause) {
        super(cause);
    }

    public InvalidTokenException(String message, Throwable cause) {
        super(message, cause);
    }

    public InvalidTokenException(String code, Object... args) {
        super(code, args);
    }
}
