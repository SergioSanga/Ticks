package com.ticks.auth.exception;

public class ProcessErrorException extends LocalizedException {

    public ProcessErrorException(String message) {
        super(message);
    }

    public ProcessErrorException(Throwable cause) {
        super(cause);
    }

    public ProcessErrorException(String message, Throwable cause) {
        super(message, cause);
    }

    public ProcessErrorException(String code, Object... args) {
        super(code, args);
    }
}
