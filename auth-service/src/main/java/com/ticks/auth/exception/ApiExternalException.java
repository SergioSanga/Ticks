package com.ticks.auth.exception;

public class ApiExternalException extends LocalizedException {

    public ApiExternalException(String message) {
        super(message);
    }

    public ApiExternalException(Throwable cause) {
        super(cause);
    }

    public ApiExternalException(String message, Throwable cause) {
        super(message, cause);
    }

    public ApiExternalException(String code, Object... args) {
        super(code, args);
    }
}
