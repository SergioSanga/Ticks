package com.ticks.message.exception;

public class ForbiddenChannelOperationException extends RuntimeException {

    public ForbiddenChannelOperationException(String message) {
        super(message);
    }
}
