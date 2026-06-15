package com.ticks.auth.exception;

public class CommandException extends LocalizedException {

    public CommandException(String message) {
        super(message);
    }

    public CommandException(Throwable cause) {
        super(cause);
    }

    public CommandException(String message, Throwable cause) {
        super(message, cause);
    }

    public CommandException(String code, Object... args) {
        super(code, args);
    }
}
