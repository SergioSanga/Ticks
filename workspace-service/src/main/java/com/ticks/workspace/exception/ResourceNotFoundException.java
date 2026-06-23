package com.ticks.workspace.exception;

public class ResourceNotFoundException extends WorkspaceException {

    public ResourceNotFoundException(String errorCode, Object... args) {
        super(errorCode, args);
    }
}
