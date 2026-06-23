package com.ticks.workspace.exception;

public class ConflictException extends WorkspaceException {

    public ConflictException(String errorCode, String message) {
        super(errorCode, message);
    }
}
