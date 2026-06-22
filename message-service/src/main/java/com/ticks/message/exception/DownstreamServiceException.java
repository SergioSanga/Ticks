package com.ticks.message.exception;

public class DownstreamServiceException extends RuntimeException {

    private final String serviceName;
    private final int downstreamStatus;
    private final String downstreamPath;

    public DownstreamServiceException(String serviceName, int downstreamStatus,
                                       String message, String downstreamPath) {
        super(message);
        this.serviceName = serviceName;
        this.downstreamStatus = downstreamStatus;
        this.downstreamPath = downstreamPath;
    }

    public String getServiceName() {
        return serviceName;
    }

    public int getDownstreamStatus() {
        return downstreamStatus;
    }

    public String getDownstreamPath() {
        return downstreamPath;
    }
}
