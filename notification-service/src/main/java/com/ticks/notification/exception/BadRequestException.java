package com.ticks.notification.exception;

public class BadRequestException extends LocalizedException {

    public BadRequestException(String code) {
        super(code);
    }

    public BadRequestException(String code, Object... args) {
        super(code, args);
    }
}
