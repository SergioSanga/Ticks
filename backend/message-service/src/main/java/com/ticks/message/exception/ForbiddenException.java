package com.ticks.message.exception;

public class ForbiddenException extends LocalizedException {

    public ForbiddenException(String code) {
        super(code);
    }

    public ForbiddenException(String code, Object... args) {
        super(code, args);
    }
}
