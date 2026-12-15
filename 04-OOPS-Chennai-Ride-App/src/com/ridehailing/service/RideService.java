package com.ridehailing.service;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.exception.PaymentProcessingException;
import com.ridehailing.model.exception.RideLifecycleException;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Vehicle;
import java.time.LocalDateTime;

public class RideService {
    public static final Money LATE_CANCELLATION_FEE = Money.of(50);
    public static final Money NO_SHOW_FEE = Money.of(50);
    public static final int NO_SHOW_WAIT_MINUTES = 5;

    private final FareService fareService;
    private final PaymentService paymentService;
    private final EarningsService earningsService;
    private final NotificationService notificationService;

    public RideService() {
        this(new FareService(), new PaymentService(), new EarningsService(), new NotificationService());
    }

    public RideService(FareService fareService, PaymentService paymentService,
                       EarningsService earningsService, NotificationService notificationService) {
        if (fareService == null || paymentService == null || earningsService == null
                || notificationService == null) {
            throw new IllegalArgumentException("Ride service dependencies are required");
        }
        this.fareService = fareService;
        this.paymentService = paymentService;
        this.earningsService = earningsService;
        this.notificationService = notificationService;
    }

    public void assertCanBook(Customer customer) {
        if (customer == null) throw new IllegalArgumentException("Customer is required");
        if (customer.hasPaymentPending()) {
            throw new IllegalStateException("Retry pending payment before booking another ride");
        }
    }

    public Ride requestRide(Customer customer, Location pickup, Location drop,
                            Vehicle vehicle,
                            LocalDateTime time, String otp) throws RideLifecycleException {
        try {
            assertCanBook(customer);
            ServiceArea.validate(pickup, drop);
            return new Ride(customer, pickup, drop, vehicle, time, otp);
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new RideLifecycleException("Ride request rejected: " + exception.getMessage(), exception);
        }
    }

    public void assignRide(Ride ride, Captain captain, LocalDateTime time) {
        if (ride == null || captain == null || time == null) {
            throw new IllegalArgumentException("Ride, captain and time are required");
        }
        if (ride.getStatus() != RideStatus.REQUESTED || captain.getStatus() != Captain.Status.AVAILABLE) {
            throw new IllegalStateException("Ride or captain is not available for assignment");
        }
        if (ride.getVehicle().getType() != captain.getVehicle().getType()) {
            throw new IllegalArgumentException("Captain vehicle type does not match the ride");
        }
        assertCanBook(ride.getCustomer());
        captain.offered();
        ride.assign(captain, time);
        captain.acceptRide();
        notificationService.notifyCaptain(captain.getId(), "Ride assigned " + ride.getId());
        notificationService.notifyCustomer(ride.getCustomer().getId(), "Captain " + captain.getName() + " assigned");
    }

    public void captainArrived(Ride ride, LocalDateTime time) {
        requireRide(ride);
        ride.arrive(time);
        notificationService.notifyCustomer(ride.getCustomer().getId(), "Captain has arrived");
    }

    public boolean verifyOtp(Ride ride, String otp, LocalDateTime time) {
        requireRide(ride);
        boolean verified = ride.verifyOtp(otp, time);
        if (!verified && ride.getStatus() == RideStatus.CANCELLED) {
            releaseCaptain(ride, ride.getPickup(), time);
            notificationService.notifyCustomer(ride.getCustomer().getId(), "Ride cancelled: OTP_FAILED");
        } else if (verified) {
            notificationService.notifyCaptain(ride.getCaptain().getId(), "Customer OTP verified");
        }
        return verified;
    }

    public void startRide(Ride ride, LocalDateTime time) {
        requireRide(ride);
        ride.start(time);
        notificationService.notifyCustomer(ride.getCustomer().getId(), "Ride started");
    }

    public void completeRide(Ride ride, LocalDateTime time) {
        requireRide(ride);
        ride.complete(time);
        releaseCaptain(ride, ride.getDrop(), time);
        notificationService.notifyCustomer(ride.getCustomer().getId(), "Ride completed");
    }

    public void completeRide(Ride ride) {
        completeRide(ride, LocalDateTime.now());
    }

    public void changeDestination(Ride ride, Location destination) {
        requireRide(ride);
        ride.changeDrop(destination);
        notificationService.notifyCustomer(ride.getCustomer().getId(),
                "Destination updated to " + destination);
    }

    public FareReceipt createFareReceipt(Ride ride, LocalDateTime time,
                                         long waitingMinutes, String couponCode) {
        requireRide(ride);
        if (ride.getStatus() != RideStatus.COMPLETED
                && ride.getStatus() != RideStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("Fare can only be created after the ride is complete");
        }
        if (time == null || waitingMinutes < 0) {
            throw new IllegalArgumentException("Time and non-negative waiting duration are required");
        }
        Customer customer = ride.getCustomer();
        Money coupon = Money.ZERO;
        if (couponCode != null && !couponCode.isBlank()) {
            if (!"FIRSTRIDE".equals(couponCode)) throw new IllegalArgumentException("Unknown coupon");
            if (!customer.getRideHistory().isEmpty() || customer.hasUsedCoupon(couponCode)) {
                throw new IllegalStateException("FIRSTRIDE is only valid on the customer's first ride");
            }
            coupon = Money.of(50);
        }
        return fareService.receipt(ride.getVehicle(), ride.getPickup(), ride.getDrop(), time,
                waitingMinutes, coupon, customer.getOutstandingFees());
    }

    public boolean noShow(Ride ride, LocalDateTime time) {
        requireRide(ride);
        if (ride.getArrivedAt() == null || time == null
                || time.isBefore(ride.getArrivedAt().plusMinutes(NO_SHOW_WAIT_MINUTES))) {
            throw new IllegalStateException("A no-show can be recorded only after the five-minute wait");
        }
        cancelRide(ride, ride.getPickup(), time, "NO_SHOW", NO_SHOW_FEE);
        return true;
    }

    public void cancelRide(Ride ride, Location location, LocalDateTime time, String reason) {
        requireRide(ride);
        boolean assigned = ride.getStatus() == RideStatus.CAPTAIN_ASSIGNED
                || ride.getStatus() == RideStatus.ARRIVED;
        cancelRide(ride, location, time, reason, assigned ? LATE_CANCELLATION_FEE : Money.ZERO);
    }

    private void cancelRide(Ride ride, Location location, LocalDateTime time,
                            String reason, Money fee) {
        if (location == null) throw new IllegalArgumentException("Cancellation location is required");
        ride.cancel(time, reason);
        if (!fee.isZero()) ride.getCustomer().addOutstandingFee(fee);
        releaseCaptain(ride, location, time);
        notificationService.notifyCustomer(ride.getCustomer().getId(),
                fee.isZero() ? "Ride cancelled: " + reason : "Ride cancelled; fee carried forward: " + fee);
        if (ride.getCaptain() != null) {
            notificationService.notifyCaptain(ride.getCaptain().getId(), "Ride cancelled: " + reason);
        }
    }

    public boolean collectPayment(Ride ride, FareReceipt receipt, Payable payable,
                                  int attempts, LocalDateTime time) {
        requireRide(ride);
        if (ride.getStatus() != RideStatus.COMPLETED && ride.getStatus() != RideStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("Ride must be completed before payment");
        }
        if (receipt == null || payable == null || time == null) {
            throw new IllegalArgumentException("Receipt, payment method and time are required");
        }
        Customer customer = ride.getCustomer();
        if (!receipt.getPreviousFees().equals(customer.getOutstandingFees())) {
            throw new IllegalStateException("Receipt does not include the customer's current outstanding fees");
        }
        if (!receipt.getCoupon().isZero()
                && (!customer.getRideHistory().isEmpty() || customer.hasUsedCoupon("FIRSTRIDE"))) {
            throw new IllegalStateException("FIRSTRIDE is only valid on the customer's first ride");
        }
        ride.setFareReceipt(receipt);
        String paymentReference;
        try {
            paymentReference = paymentService.collectOrThrow(payable, receipt.getTotal(), attempts);
        } catch (PaymentProcessingException exception) {
            ride.markPaymentPending();
            ride.getCustomer().markPaymentPending(ride.getId());
            notificationService.notifyCustomer(ride.getCustomer().getId(), "Payment pending for " + ride.getId());
            return false;
        }
        settlePayment(ride, payable, receipt, time, paymentReference);
        return true;
    }

    public boolean retryPayment(Ride ride, Payable payable, int attempts, LocalDateTime time) {
        requireRide(ride);
        if (ride.getStatus() != RideStatus.PAYMENT_PENDING || ride.getFareReceipt() == null) {
            throw new IllegalStateException("Ride has no pending payment");
        }
        if (!ride.getId().equals(ride.getCustomer().getPendingPaymentRideId())) {
            throw new IllegalStateException("Customer pending payment does not match ride");
        }
        return collectPayment(ride, ride.getFareReceipt(), payable, attempts, time);
    }

    public void rateCaptain(Ride ride, int stars) {
        requireRide(ride);
        ride.rateCaptain(stars);
    }

    public EarningsService getEarningsService() { return earningsService; }
    public NotificationService getNotificationService() { return notificationService; }

    private void settlePayment(Ride ride, Payable payable, FareReceipt receipt,
                               LocalDateTime time, String paymentReference) {
        ride.markPaid(paymentReference, time);
        Customer customer = ride.getCustomer();
        if (customer.hasPaymentPending()) customer.clearPaymentPending(ride.getId());
        customer.clearOutstandingFees();
        if (!receipt.getCoupon().isZero()) customer.useCoupon("FIRSTRIDE");
        customer.addRide(ride.getId());
        earningsService.recordPaidRide(ride.getCaptain(), receipt, payable.isCash());
        notificationService.notifyCustomer(customer.getId(), "Payment successful: " + paymentReference);
    }

    private static void releaseCaptain(Ride ride, Location location, LocalDateTime time) {
        Captain captain = ride.getCaptain();
        if (captain != null && captain.getStatus() == Captain.Status.ON_RIDE) {
            captain.release(location, time);
        }
    }

    private static void requireRide(Ride ride) {
        if (ride == null) throw new IllegalArgumentException("Ride is required");
    }
}
