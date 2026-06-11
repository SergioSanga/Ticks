package com.ticks.auth.exception;

public class InvalidPasswordException extends LocalizedException {

    public InvalidPasswordException(String code, Object... args) {
        super(code, args);
    }
}
