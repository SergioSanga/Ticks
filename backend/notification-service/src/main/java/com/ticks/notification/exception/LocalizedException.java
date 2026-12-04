package com.ticks.notification.exception;

public abstract class LocalizedException extends RuntimeException {

    private final transient Object[] args;

    protected LocalizedException(String message) {
        super(message);
        this.args = null;
    }

    protected LocalizedException(Throwable cause) {
        super(cause);
        this.args = null;
    }

    protected LocalizedException(String message, Throwable cause) {
        super(message, cause);
        this.args = null;
    }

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
