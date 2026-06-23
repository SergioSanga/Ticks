package com.ticks.workspace.exception;

public class AccessDeniedException extends LocalizedException {

    public AccessDeniedException(String code, Object... args) {
        super(code, args);
    }
}
