package com.ticks.notification.exception;

public class NotFoundException extends LocalizedException {

    public NotFoundException(String code, Object... args) {
        super(code, args);
    }
}
