package com.ridehailing.model.user;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.vehicle.Vehicle;
import java.time.LocalDateTime;

public final class Captain extends User {
    public enum Status { KYC_PENDING, OFFLINE, AVAILABLE, ON_RIDE }

    private final Vehicle vehicle;
    private Status status = Status.KYC_PENDING;
    private final double maxPreferredTripKm;
    private Money duesOwed;
    private int offersReceived;
    private int offersAccepted;
    private int offersRejected;
    private LocalDateTime lastDropAt;
    private boolean flagged;

    public Captain(String name, String phone, Vehicle vehicle, Location location) {
        this(name, phone, vehicle, location, 60, Money.ZERO);
    }

    public Captain(String name, String phone, Vehicle vehicle, Location location,
                   double maxPreferredTripKm) {
        this(name, phone, vehicle, location, maxPreferredTripKm, Money.ZERO);
    }

    public Captain(String name, String phone, Vehicle vehicle, Location location,
                   double maxPreferredTripKm, Money duesOwed) {
        super("CAP-", name, phone, location);
        if (vehicle == null || duesOwed == null
                || !Double.isFinite(maxPreferredTripKm) || maxPreferredTripKm <= 0) {
            throw new IllegalArgumentException("Vehicle, positive trip range and dues are required");
        }
        this.vehicle = vehicle;
        this.maxPreferredTripKm = maxPreferredTripKm;
        this.duesOwed = duesOwed;
    }

    @Override
    public String getRole() { return "Captain"; }

    public Vehicle getVehicle() { return vehicle; }
    public Status getStatus() { return status; }
    public Money getDuesOwed() { return duesOwed; }
    public double getMaxPreferredTripKm() { return maxPreferredTripKm; }
    public int getOffersReceived() { return offersReceived; }
    public int getOffersAccepted() { return offersAccepted; }
    public int getOffersRejected() { return offersRejected; }
    public LocalDateTime getLastDropAt() { return lastDropAt; }
    public boolean isFlagged() {
        return flagged || (getRatingCount() >= 3 && getAverageRating() < 3.0)
                || (offersReceived >= 5 && acceptanceRate() < 20.0);
    }

    public void verifyKyc() {
        if (status != Status.KYC_PENDING) throw new IllegalStateException("KYC already processed");
        status = Status.OFFLINE;
    }

    public void goOnline() {
        if (status != Status.OFFLINE) throw new IllegalStateException("Captain must be KYC verified and offline");
        status = Status.AVAILABLE;
    }

    public void goOffline() {
        if (status == Status.ON_RIDE) throw new IllegalStateException("Captain is busy");
        if (status != Status.AVAILABLE && status != Status.OFFLINE) {
            throw new IllegalStateException("Captain must be KYC verified");
        }
        status = Status.OFFLINE;
    }

    public void acceptRide() {
        if (status != Status.AVAILABLE) throw new IllegalStateException("Captain unavailable");
        if (offersAccepted + offersRejected >= offersReceived) {
            throw new IllegalStateException("Captain has no outstanding ride offer");
        }
        status = Status.ON_RIDE;
        offersAccepted++;
    }

    public void release(Location location) {
        if (location == null) throw new IllegalArgumentException("Release location is required");
        moveTo(location);
        status = Status.AVAILABLE;
    }

    public void release(Location location, LocalDateTime time) {
        if (time == null) throw new IllegalArgumentException("Drop time is required");
        release(location);
        lastDropAt = time;
    }

    public void offered() {
        offersReceived++;
    }

    public void rejectedOffer() {
        if (offersRejected >= offersReceived - offersAccepted) {
            throw new IllegalStateException("Captain has no outstanding offer");
        }
        offersRejected++;
    }

    public void addDues(Money amount) {
        if (amount == null) throw new IllegalArgumentException("Dues amount is required");
        duesOwed = duesOwed.plus(amount);
    }

    public void settleDues() { duesOwed = Money.ZERO; }

    public double acceptanceRate() {
        return offersReceived == 0 ? 0 : 100.0 * offersAccepted / offersReceived;
    }

    public void setFlagged(boolean flagged) { this.flagged = flagged; }
}
