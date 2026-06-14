package com.ticks.auth.exception;

public class MfaException extends LocalizedException {

    public MfaException(String code, Object... args) {
        super(code, args);
    }
}
