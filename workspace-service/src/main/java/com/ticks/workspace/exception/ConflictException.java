package com.ticks.workspace.exception;

public class ConflictException extends WorkspaceException {

    public ConflictException(String errorCode, Object... args) {
        super(errorCode, args);
    }
}
