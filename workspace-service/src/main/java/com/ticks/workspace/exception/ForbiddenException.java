package com.ticks.workspace.exception;

public class ForbiddenException extends LocalizedException {

    public ForbiddenException(String code, Object... args) {
        super(code, args);
    }
}
