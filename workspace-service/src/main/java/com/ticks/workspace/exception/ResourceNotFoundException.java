package com.ticks.workspace.exception;

public class ResourceNotFoundException extends LocalizedException {

    public ResourceNotFoundException(String code, Object... args) {
        super(code, args);
    }
}
