package com.ticks.workspace.exception;

public class AccessDeniedException extends WorkspaceException {

    public AccessDeniedException(String errorCode, Object... args) {
        super(errorCode, args);
    }
}
