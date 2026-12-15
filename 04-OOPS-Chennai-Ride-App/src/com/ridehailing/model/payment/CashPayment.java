package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;

public final class CashPayment implements Payable {
    @Override
    public boolean pay(Money amount) {
        if (amount == null || amount.isZero()) throw new IllegalArgumentException("Payment amount is required");
        return true;
    }

    @Override
    public String reference() { return "CASH"; }

    @Override
    public boolean isCash() { return true; }
}
