package com.ticks.workspace.exception;

public class AccessDeniedException extends WorkspaceException {

    public AccessDeniedException(String errorCode, String message) {
        super(errorCode, message);
    }
}
