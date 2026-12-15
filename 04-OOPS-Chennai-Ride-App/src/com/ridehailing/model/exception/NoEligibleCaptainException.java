package com.ridehailing.model.exception;

public final class NoEligibleCaptainException extends RideAppException {
    private static final long serialVersionUID = 1L;

    public NoEligibleCaptainException(String message) { super(message); }
}
