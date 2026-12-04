package com.ticks.workspace.exception;

public class ConflictException extends LocalizedException {

    public ConflictException(String code, Object... args) {
        super(code, args);
    }
}
