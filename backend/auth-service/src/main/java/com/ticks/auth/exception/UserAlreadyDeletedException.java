package com.ticks.auth.exception;

import java.util.UUID;

public class UserAlreadyDeletedException extends LocalizedException {

    public UserAlreadyDeletedException(String message) {
        super(message);
    }

    public UserAlreadyDeletedException(Throwable cause) {
        super(cause);
    }

    public UserAlreadyDeletedException(String message, Throwable cause) {
        super(message, cause);
    }

    public UserAlreadyDeletedException(UUID id) {
        super("error.user.already_deleted", id);
    }
}
