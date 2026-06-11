package com.ticks.auth.exception;

public class InvalidTokenException extends LocalizedException {

    public InvalidTokenException(String code, Object... args) {
        super(code, args);
    }
}
