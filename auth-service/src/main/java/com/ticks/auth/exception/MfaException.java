package com.ticks.auth.exception;

public class MfaException extends RuntimeException {
    public MfaException(String message) {
        super(message);
    }
}
