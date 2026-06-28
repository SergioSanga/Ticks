package com.ticks.notification.exception;

public class ConflictException extends LocalizedException {

    public ConflictException(String code) {
        super(code);
    }

    public ConflictException(String code, Object... args) {
        super(code, args);
    }
}
