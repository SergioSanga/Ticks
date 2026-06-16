package com.ticks.auth.exception;

public class MfaException extends LocalizedException {

    public MfaException(String message) {
        super(message);
    }

    public MfaException(Throwable cause) {
        super(cause);
    }

    public MfaException(String message, Throwable cause) {
        super(message, cause);
    }

    public MfaException(String code, Object... args) {
        super(code, args);
    }
}
