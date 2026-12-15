package com.ridehailing.model.user;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Customer extends User {
    private final String upiId;
    private Money wallet = Money.ZERO;
    private Money outstandingFees = Money.ZERO;
    private final List<String> rideHistory = new ArrayList<>();
    private final Set<String> usedCoupons = new HashSet<>();
    private String pendingPaymentRideId;

    public Customer(String name, String phone, String upiId, Location location) {
        super("CUS-", name, phone, location);
        if (upiId == null || !upiId.matches("[A-Za-z0-9._-]+@[A-Za-z0-9.-]+")) {
            throw new IllegalArgumentException("A valid UPI ID is required");
        }
        this.upiId = upiId;
    }

    @Override
    public String getRole() { return "Customer"; }

    public String getUpiId() { return upiId; }
    public Money getWalletBalance() { return wallet; }
    public Money getOutstandingFees() { return outstandingFees; }
    public boolean hasPaymentPending() { return pendingPaymentRideId != null; }
    public String getPendingPaymentRideId() { return pendingPaymentRideId; }

    public void topUpWallet(Money amount) {
        if (amount == null || amount.isZero() || amount.isGreaterThan(Money.of(10000))) {
            throw new IllegalArgumentException("Top-up must be positive and at most ₹10,000");
        }
        wallet = wallet.plus(amount);
    }

    public void debitWallet(Money amount) {
        if (amount == null) throw new IllegalArgumentException("Payment amount is required");
        if (wallet.isLessThan(amount)) throw new IllegalStateException("Insufficient wallet balance");
        wallet = wallet.minus(amount);
    }

    public void addRide(String rideId) {
        if (rideId == null || rideId.isBlank()) throw new IllegalArgumentException("Ride ID is required");
        rideHistory.add(rideId);
    }

    public List<String> getRideHistory() { return Collections.unmodifiableList(rideHistory); }

    public void addOutstandingFee(Money amount) {
        if (amount == null) throw new IllegalArgumentException("Fee amount is required");
        outstandingFees = outstandingFees.plus(amount);
    }

    public void clearOutstandingFees() { outstandingFees = Money.ZERO; }

    public boolean hasUsedCoupon(String code) { return usedCoupons.contains(code); }

    public void useCoupon(String code) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Coupon code is required");
        if (!usedCoupons.add(code)) throw new IllegalStateException("Coupon has already been used");
    }

    public void markPaymentPending(String rideId) {
        if (rideId == null || rideId.isBlank()) throw new IllegalArgumentException("Ride ID is required");
        if (pendingPaymentRideId != null && !pendingPaymentRideId.equals(rideId)) {
            throw new IllegalStateException("Another ride payment is already pending");
        }
        pendingPaymentRideId = rideId;
    }

    public void clearPaymentPending(String rideId) {
        if (pendingPaymentRideId == null || !pendingPaymentRideId.equals(rideId)) {
            throw new IllegalStateException("Pending payment ride does not match");
        }
        pendingPaymentRideId = null;
    }
}
