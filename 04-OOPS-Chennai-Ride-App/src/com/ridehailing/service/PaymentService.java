package com.ridehailing.service;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.exception.PaymentProcessingException;
import com.ridehailing.model.payment.Payable;
import java.time.LocalDateTime;

public class PaymentService {

    public boolean collect(Payable payable, Money amount) {
        if (payable == null || amount == null || amount.isZero()) {
            throw new IllegalArgumentException("Payment details required");
        }
        return payable.pay(amount);
    }

    public boolean collectWithRetry(Payable payable, Money amount, int maxAttempts) {
        if (payable == null || amount == null || amount.isZero()) {
            throw new IllegalArgumentException("Payment details required");
        }
        if (maxAttempts <= 0) {
            throw new IllegalArgumentException("Attempts must be positive");
        }

        for (int i = 0; i < maxAttempts; i++) {
            if (collect(payable, amount)) return true;
        }
        return false;
    }

    public String collectOrThrow(Payable payable, Money amount, int maxAttempts)
            throws PaymentProcessingException {
        if (!collectWithRetry(payable, amount, maxAttempts)) {
            throw new PaymentProcessingException("Payment failed after " + maxAttempts + " attempts");
        }
        return payable.reference();
    }
}