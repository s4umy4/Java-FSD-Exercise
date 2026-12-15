package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;

public interface Payable {
    boolean pay(Money amount);
    String reference();
    default boolean isCash() { return false; }
}
