package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;

public final class WalletPayment implements Payable {
    private final Customer customer;

    public WalletPayment(Customer customer) {
        if (customer == null) throw new IllegalArgumentException("Customer is required");
        this.customer = customer;
    }

    @Override
    public boolean pay(Money amount) {
        if (amount == null || amount.isZero()) throw new IllegalArgumentException("Payment amount is required");
        if (customer.getWalletBalance().isLessThan(amount)) return false;
        customer.debitWallet(amount);
        return true;
    }

    @Override
    public String reference() {
        return "WALLET";
    }
}