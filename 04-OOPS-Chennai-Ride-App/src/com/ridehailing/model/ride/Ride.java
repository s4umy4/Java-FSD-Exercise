package com.ridehailing.model.ride;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Vehicle;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public final class Ride {
    private static final AtomicInteger IDS = new AtomicInteger(1);

    private final String id = "RIDE-" + IDS.getAndIncrement();
    private final Customer customer;
    private final Location pickup;
    private Location drop;
    private final Vehicle vehicle;
    private Captain captain;
    private RideStatus status = RideStatus.REQUESTED;
    private final LocalDateTime bookedAt;
    private final String otp;
    private int otpFailures;
    private boolean otpVerified;
    private LocalDateTime arrivedAt;
    private final List<String> timeline = new ArrayList<>();
    private String cancellationReason;
    private String paymentReference;
    private FareReceipt fareReceipt;
    private boolean rated;

    public Ride(Customer customer, Location pickup, Location drop, Vehicle vehicle,
                LocalDateTime bookedAt, String otp) {
        if (customer == null || pickup == null || drop == null || vehicle == null
                || bookedAt == null || otp == null || !otp.matches("\\d{4}")) {
            throw new IllegalArgumentException("Ride details and a four-digit OTP are required");
        }
        this.customer = customer;
        this.pickup = pickup;
        this.drop = drop;
        ServiceArea.validate(pickup, drop);
        this.vehicle = vehicle;
        this.bookedAt = bookedAt;
        this.otp = otp;
        timeline.add(bookedAt + " booked");
    }

    public String getId() { return id; }
    public Customer getCustomer() { return customer; }
    public Location getPickup() { return pickup; }
    public Location getDrop() { return drop; }
    public Vehicle getVehicle() { return vehicle; }
    public Captain getCaptain() { return captain; }
    public RideStatus getStatus() { return status; }
    public LocalDateTime getBookedAt() { return bookedAt; }
    public int getOtpFailures() { return otpFailures; }
    public boolean isOtpVerified() { return otpVerified; }
    public LocalDateTime getArrivedAt() { return arrivedAt; }
    public String getCancellationReason() { return cancellationReason; }
    public String getPaymentReference() { return paymentReference; }
    public FareReceipt getFareReceipt() { return fareReceipt; }
    public boolean isRated() { return rated; }
    public List<String> getTimeline() { return Collections.unmodifiableList(timeline); }

    public void assign(Captain captain, LocalDateTime time) {
        require(RideStatus.REQUESTED);
        if (captain == null || time == null) throw new IllegalArgumentException("Captain and time are required");
        if (captain.getStatus() != Captain.Status.AVAILABLE) {
            throw new IllegalStateException("Captain must be available to accept a ride");
        }
        this.captain = captain;
        status = RideStatus.CAPTAIN_ASSIGNED;
        timeline.add(time + " captain assigned: " + captain.getName());
    }

    public void arrive(LocalDateTime time) {
        require(RideStatus.CAPTAIN_ASSIGNED);
        if (time == null) throw new IllegalArgumentException("Time is required");
        arrivedAt = time;
        addTimeline(time, "captain arrived");
        status = RideStatus.ARRIVED;
    }

    public boolean verifyOtp(String value, LocalDateTime time) {
        require(RideStatus.ARRIVED);
        if (time == null) throw new IllegalArgumentException("Time is required");
        if (otp.equals(value)) {
            otpVerified = true;
            timeline.add(time + " OTP verified");
            return true;
        }
        otpFailures++;
        timeline.add(time + " wrong OTP (" + otpFailures + ")");
        if (otpFailures >= 3) {
            status = RideStatus.CANCELLED;
            cancellationReason = "OTP_FAILED";
            timeline.add(time + " cancelled: OTP_FAILED");
        }
        return false;
    }

    public void start(LocalDateTime time) {
        require(RideStatus.ARRIVED);
        if (!otpVerified) throw new IllegalStateException("OTP must be verified before starting");
        addTimeline(time, "trip started");
        status = RideStatus.IN_PROGRESS;
    }

    public void complete(LocalDateTime time) {
        require(RideStatus.IN_PROGRESS);
        addTimeline(time, "trip completed");
        status = RideStatus.COMPLETED;
    }

    public void cancel(LocalDateTime time, String reason) {
        if (time == null || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Cancellation time and reason are required");
        }
        if (status == RideStatus.IN_PROGRESS || status == RideStatus.COMPLETED
                || status == RideStatus.PAYMENT_PENDING || status == RideStatus.PAID
                || status == RideStatus.CANCELLED) {
            throw new IllegalStateException("Cannot cancel this ride");
        }
        status = RideStatus.CANCELLED;
        cancellationReason = reason;
        timeline.add(time + " cancelled: " + reason);
    }

    public void changeDrop(Location destination) {
        require(RideStatus.IN_PROGRESS);
        if (destination == null) throw new IllegalArgumentException("Destination is required");
        ServiceArea.validate(pickup, destination);
        drop = destination;
        timeline.add("Destination changed to " + destination);
    }

    public void rateCaptain(int stars) {
        if (status != RideStatus.PAID && status != RideStatus.COMPLETED) {
            throw new IllegalStateException("Only a completed ride can be rated");
        }
        if (captain == null || rated) throw new IllegalStateException("Ride cannot be rated again");
        captain.receiveRating(stars);
        rated = true;
    }

    public void setFareReceipt(FareReceipt receipt) {
        if (status != RideStatus.COMPLETED && status != RideStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("Fare can only be recorded after trip completion");
        }
        if (receipt == null) throw new IllegalArgumentException("Fare receipt is required");
        if (fareReceipt != null && fareReceipt != receipt) {
            throw new IllegalStateException("A recorded fare receipt cannot be replaced");
        }
        fareReceipt = receipt;
    }

    public void markPaymentPending() {
        if (status != RideStatus.COMPLETED && status != RideStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("Ride is not awaiting payment");
        }
        status = RideStatus.PAYMENT_PENDING;
        timeline.add("PAYMENT_PENDING");
    }

    public void markPaid(String reference, LocalDateTime time) {
        if (status != RideStatus.COMPLETED && status != RideStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("Ride is not awaiting payment");
        }
        if (reference == null || reference.isBlank() || time == null) {
            throw new IllegalArgumentException("Payment reference and time are required");
        }
        paymentReference = reference;
        status = RideStatus.PAID;
        timeline.add(time + " paid: " + paymentReference);
    }

    private void addTimeline(LocalDateTime time, String event) {
        if (time == null) throw new IllegalArgumentException("Time is required");
        timeline.add(time + " " + event);
    }

    private void require(RideStatus expected) {
        if (status != expected) throw new IllegalStateException("Expected " + expected + " but ride is " + status);
    }
}
