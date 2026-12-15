package com.ridehailing.model.common;
import java.math.*;
import java.util.Objects;
public final class Money implements Comparable<Money> {
    public static final Money ZERO = new Money(BigDecimal.ZERO);
    private final BigDecimal amount;
    private Money(BigDecimal value) {
        if (value.signum() < 0) throw new IllegalArgumentException("Money cannot be negative");
        amount = value.setScale(2, RoundingMode.HALF_UP);
    }
    public static Money of(long n) { return new Money(BigDecimal.valueOf(n)); }
    public static Money of(String n) {
        if (n == null || n.isBlank()) throw new IllegalArgumentException("Amount is required");
        return new Money(new BigDecimal(n));
    }
    public static Money of(BigDecimal n) {
        if (n == null) throw new IllegalArgumentException("Amount is required");
        return new Money(n);
    }
    public Money plus(Money m) { return of(amount.add(require(m).amount)); }
    public Money minus(Money m) { return of(amount.subtract(require(m).amount)); }
    public Money times(double n) {
        if (!Double.isFinite(n) || n < 0) throw new IllegalArgumentException("Multiplier must be finite and non-negative");
        return of(amount.multiply(BigDecimal.valueOf(n)));
    }
    public Money percent(int p) {
        if (p < 0) throw new IllegalArgumentException("Percentage cannot be negative");
        return of(amount.multiply(BigDecimal.valueOf(p)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
    }
    public boolean isZero(){ return amount.signum()==0; }
    public boolean isGreaterThan(Money m){ return compareTo(m)>0; }
    public boolean isLessThan(Money m){ return compareTo(m)<0; }
    public static Money max(Money a, Money b){ return require(a).compareTo(require(b))>=0?a:b; }
    public static Money min(Money a, Money b){ return require(a).compareTo(require(b))<=0?a:b; }
    public BigDecimal decimal(){ return amount; }
    public int compareTo(Money m){ return amount.compareTo(require(m).amount); }
    public boolean equals(Object o){ return o instanceof Money m && amount.compareTo(m.amount)==0; }
    public int hashCode(){ return Objects.hash(amount.stripTrailingZeros()); }
    public String toString(){ return "₹"+amount.toPlainString(); }

    private static Money require(Money money) {
        if (money == null) throw new IllegalArgumentException("Money value is required");
        return money;
    }
}
