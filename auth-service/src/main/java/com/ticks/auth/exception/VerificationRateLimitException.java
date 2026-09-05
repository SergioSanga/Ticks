package com.ticks.auth.exception;

public class VerificationRateLimitException extends LocalizedException {

    public VerificationRateLimitException(String code) {
        super(code);
    }
}
