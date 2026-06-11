package com.ticks.auth.exception;

public abstract class LocalizedException extends RuntimeException {

    private final transient Object[] args;

    protected LocalizedException(String code, Object... args) {
        super(code);
        this.args = args;
    }

    public String getCode() {
        return getMessage();
    }

    public Object[] getArgs() {
        return args;
    }
}
