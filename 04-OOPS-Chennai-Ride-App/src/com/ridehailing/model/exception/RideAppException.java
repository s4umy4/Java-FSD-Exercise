package com.ridehailing.model.exception;

public class RideAppException extends Exception {
    private static final long serialVersionUID = 1L;

    public RideAppException(String message) { super(message); }
    public RideAppException(String message, Throwable cause) { super(message, cause); }
}
