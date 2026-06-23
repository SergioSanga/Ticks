package com.ticks.workspace.exception;

public abstract class WorkspaceException extends RuntimeException {

    private final String errorCode;
    private final transient Object[] args;

    protected WorkspaceException(String errorCode, Object... args) {
        super(errorCode);
        this.errorCode = errorCode;
        this.args = args;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public Object[] getArgs() {
        return args;
    }
}
