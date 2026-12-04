package com.ticks.auth.exception;

public class EmailException extends LocalizedException {

    public EmailException(String message) {
        super(message);
    }

    public EmailException(Throwable cause) {
        super(cause);
    }

    public EmailException(String message, Throwable cause) {
        super(message, cause);
    }

    public EmailException(String code, Object... args) {
        super(code, args);
    }
}
