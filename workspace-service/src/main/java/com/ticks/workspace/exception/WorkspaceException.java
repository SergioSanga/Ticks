package com.ticks.workspace.exception;

public abstract class WorkspaceException extends RuntimeException {

    private final String errorCode;

    protected WorkspaceException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected WorkspaceException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
