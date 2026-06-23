package com.ticks.workspace.exception;

public class ResourceNotFoundException extends WorkspaceException {

    public ResourceNotFoundException(String errorCode, String message) {
        super(errorCode, message);
    }
}
