package com.ridehailing.model.exception;

public final class RideLifecycleException extends RideAppException {
    private static final long serialVersionUID = 1L;

    public RideLifecycleException(String message) { super(message); }
    public RideLifecycleException(String message, Throwable cause) { super(message, cause); }
}
