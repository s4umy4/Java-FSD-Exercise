package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import java.util.Random;

public final class UpiPayment implements Payable {
    private final Random random;
    private final boolean bankAvailable;

    public UpiPayment(Random random, boolean available) {
        if (random == null) throw new IllegalArgumentException("Random generator is required");
        this.random = random;
        this.bankAvailable = available;
    }

    @Override
    public boolean pay(Money amount) {
        if (amount == null || amount.isZero()) throw new IllegalArgumentException("Payment amount is required");
        return bankAvailable;
    }

    @Override
    public String reference() { return "UPI-" + (100000 + random.nextInt(900000)); }
}
