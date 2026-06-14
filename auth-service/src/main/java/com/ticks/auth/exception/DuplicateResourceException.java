package com.ticks.auth.exception;

public class DuplicateResourceException extends LocalizedException {

    public DuplicateResourceException(String code, Object... args) {
        super(code, args);
    }
}
