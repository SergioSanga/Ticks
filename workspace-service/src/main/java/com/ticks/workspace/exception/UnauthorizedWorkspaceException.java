package com.ticks.workspace.exception;

public class UnauthorizedWorkspaceException extends RuntimeException {
    public UnauthorizedWorkspaceException(String message) {
        super(message);
    }
}