package com.ticks.auth.exception;

public class InvalidPasswordException extends LocalizedException {

    public InvalidPasswordException(String message) {
        super(message);
    }

    public InvalidPasswordException(Throwable cause) {
        super(cause);
    }

    public InvalidPasswordException(String message, Throwable cause) {
        super(message, cause);
    }

    public InvalidPasswordException(String code, Object... args) {
        super(code, args);
    }
}
