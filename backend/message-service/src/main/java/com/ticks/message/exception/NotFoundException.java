package com.ticks.message.exception;

public class NotFoundException extends LocalizedException {

    public NotFoundException(String code) {
        super(code);
    }

    public NotFoundException(String code, Object... args) {
        super(code, args);
    }
}
