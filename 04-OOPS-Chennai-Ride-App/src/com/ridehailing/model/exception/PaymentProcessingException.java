package com.ridehailing.model.exception;

public final class PaymentProcessingException extends RideAppException {
    private static final long serialVersionUID = 1L;

    public PaymentProcessingException(String message) { super(message); }
}
