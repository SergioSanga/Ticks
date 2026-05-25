package com.ticks.auth.exception;

import java.util.UUID;

public class UserAlreadyDeletedException extends RuntimeException {

    public UserAlreadyDeletedException(UUID id) {
        super("User already deleted: " + id);
    }
}
