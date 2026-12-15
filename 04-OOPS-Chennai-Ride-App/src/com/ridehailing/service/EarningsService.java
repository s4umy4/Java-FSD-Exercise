package com.ridehailing.service;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.user.Captain;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class EarningsService {
    public static final int PLATFORM_COMMISSION_PERCENT = 20;

    private final Map<String, Money> earnings = new LinkedHashMap<>();
    private Money customerCollections = Money.ZERO;
    private Money captainPayouts = Money.ZERO;
    private Money platformCommission = Money.ZERO;
    private Money taxCollected = Money.ZERO;
    private Money carriedFees = Money.ZERO;

    public void recordEarning(Captain captain, Money amount) {
        require(captain, amount);
        addCaptainEarning(captain, amount);
    }

    public void recordPaidRide(Captain captain, FareReceipt receipt, boolean cashPayment) {
        if (captain == null || receipt == null) {
            throw new IllegalArgumentException("Captain and receipt are required");
        }

        Money taxableFare = receipt.getTaxableAmount();
        Money commission = taxableFare.percent(PLATFORM_COMMISSION_PERCENT);
        Money captainEarning = taxableFare.minus(commission);

        addCaptainEarning(captain, captainEarning);
        platformCommission = platformCommission.plus(commission);
        taxCollected = taxCollected.plus(receipt.getGst());
        carriedFees = carriedFees.plus(receipt.getPreviousFees());
        customerCollections = customerCollections.plus(receipt.getTotal());
        if (cashPayment) {
            captain.addDues(commission.plus(receipt.getGst()).plus(receipt.getPreviousFees()));
        }
    }

    public Money getEarnings(Captain captain) {
        if (captain == null) throw new IllegalArgumentException("Captain is required");
        return earnings.getOrDefault(captain.getId(), Money.ZERO);
    }

    public Map<String, Money> getAllEarnings() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(earnings));
    }
    public Money getCustomerCollections() { return customerCollections; }
    public Money getCaptainPayouts() { return captainPayouts; }
    public Money getPlatformCommission() { return platformCommission; }
    public Money getTaxCollected() { return taxCollected; }
    public Money getCarriedFees() { return carriedFees; }

    public boolean areBooksBalanced() {
        return customerCollections.equals(captainPayouts.plus(platformCommission)
                .plus(taxCollected).plus(carriedFees));
    }

    public String getBooksStatus() { return areBooksBalanced() ? "YES" : "NO"; }

    private void addCaptainEarning(Captain captain, Money amount) {
        earnings.merge(captain.getId(), amount, Money::plus);
        captainPayouts = captainPayouts.plus(amount);
    }

    private static void require(Captain captain, Money amount) {
        if (captain == null || amount == null) {
            throw new IllegalArgumentException("Captain and amount required");
        }
    }
}
