package com.ticks.auth.exception;

public class AccountLockedException extends LocalizedException {

    public AccountLockedException(String code, Object... args) {
        super(code, args);
    }
}
