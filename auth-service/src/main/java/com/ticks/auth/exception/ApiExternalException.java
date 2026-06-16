package com.ticks.auth.exception;

public class ApiExternalException extends RuntimeException {

    public ApiExternalException(String message) {
        super(message);
    }

    public ApiExternalException(Throwable cause) {
        super(cause);
    }

    public ApiExternalException(String message, Throwable cause) {
        super(message, cause);
    }
}
