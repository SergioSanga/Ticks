package com.ticks.auth.exception;

public class UserNotFoundException extends LocalizedException {

    public UserNotFoundException(String message) {
        super(message);
    }

    public UserNotFoundException(Throwable cause) {
        super(cause);
    }

    public UserNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

    public UserNotFoundException(String code, Object... args) {
        super(code, args);
    }
}
