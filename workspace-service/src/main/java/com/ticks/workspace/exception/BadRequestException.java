package com.ticks.workspace.exception;

public class BadRequestException extends LocalizedException {

    public BadRequestException(String code, Object... args) {
        super(code, args);
    }
}
