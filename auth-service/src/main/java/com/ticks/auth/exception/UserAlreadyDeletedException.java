package com.ticks.auth.exception;

import java.util.UUID;

public class UserAlreadyDeletedException extends LocalizedException {

    public UserAlreadyDeletedException(UUID id) {
        super("error.user.already_deleted", id);
    }
}
