package com.ridehailing.app;

import com.ridehailing.model.common.ChennaiPlaces;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.exception.RideAppException;
import com.ridehailing.model.payment.CashPayment;
import com.ridehailing.model.payment.UpiPayment;
import com.ridehailing.model.payment.WalletPayment;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.CabEconomy;
import com.ridehailing.model.vehicle.CabPremium;
import com.ridehailing.model.vehicle.Vehicle;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.service.EarningsService;
import com.ridehailing.service.FareService;
import com.ridehailing.service.LeaderboardService;
import com.ridehailing.service.MatchingService;
import com.ridehailing.service.NotificationService;
import com.ridehailing.service.PaymentService;
import com.ridehailing.service.RideService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

public final class SimulatedDay {
    private static final Location PICKUP = ChennaiPlaces.EGMORE;
    private static final Location DROP = ChennaiPlaces.TAMBARAM;
    private static final LocalDateTime DAY = LocalDateTime.of(2026, 12, 10, 9, 10);
    private static int nextPhone = 1;
    private static int nextRegistration = 1000;

    private final FareService fares = new FareService();
    private final PaymentService payment = new PaymentService();
    private final EarningsService earnings = new EarningsService();
    private final NotificationService notifications = new NotificationService();
    private final RideService rides = new RideService(fares, payment, earnings, notifications);
    private final MatchingService matching = new MatchingService();
    private Customer cancellationCustomer;
    private Customer noShowCustomer;

    private SimulatedDay() {}

    public static void run() throws RideAppException {
        new SimulatedDay().runScenarios();
    }

    private void runScenarios() throws RideAppException {
        System.out.println("========== CHENNAI RIDE APP — SIMULATED DAY ==========");
        fareEstimates();
        walletHappyPath();
        longTripMatching();
        lateCancellation();
        customerNoShow();
        otpScenarios();
        destinationScenarios();
        pendingPaymentRetry();
        cashDuesMatching();
        nightCouponRide();
        ratingsAndLeaderboard();
        endOfDayBooks();
        System.out.println("\nNotifications recorded: " + notifications.getNotifications().size());
    }

    private void fareEstimates() {
        System.out.println("\nSCENARIO 1 — FARE ESTIMATES: Egmore -> Tambaram at 09:10");
        for (VehicleType type : VehicleType.values()) {
            Vehicle vehicle = vehicle(type);
            System.out.println(type + " | " + fares.estimate(vehicle, PICKUP, DROP, DAY));
        }
    }

    private void walletHappyPath() throws RideAppException {
        System.out.println("\nSCENARIO 2 — CAB ECONOMY HAPPY PATH (WALLET)");
        Customer customer = customer("Wallet customer");
        customer.topUpWallet(Money.of(2000));
        Captain captain = captain("Wallet captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Ride ride = startRide(customer, captain, captain.getVehicle(), PICKUP, DROP, DAY, "1234");
        complete(ride, DAY.plusMinutes(35));
        FareReceipt receipt = rides.createFareReceipt(ride, DAY.plusMinutes(35), 2, null);
        boolean paid = rides.collectPayment(ride, receipt, new WalletPayment(customer), 1, DAY.plusMinutes(36));
        System.out.println("Ride " + ride.getId() + " | " + ride.getStatus()
                + " | " + (paid ? "Wallet payment successful" : "Payment pending"));
    }

    private void longTripMatching() throws RideAppException {
        System.out.println("\nSCENARIO 3 — LONG TRIP / NEXT ELIGIBLE OFFER");
        Vehicle vehicle = new CabEconomy(registration(), "Dzire");
        Captain shortTripCaptain = captain("Short-trip captain",
                new CabEconomy(registration(), "Dzire"), 5, Money.ZERO);
        Captain nextCaptain = captain("Next captain",
                new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        String rejection = matching.eligibilityFailure(shortTripCaptain, PICKUP, DROP,
                VehicleType.CAB_ECONOMY, false);
        System.out.println(shortTripCaptain.getName() + " skipped: " + rejection);
        Captain selected = matching.requireCaptain(PICKUP, DROP, VehicleType.CAB_ECONOMY,
                false, List.of(shortTripCaptain, nextCaptain));
        Ride ride = startRide(customer("Matching customer"), selected, vehicle,
                PICKUP, DROP, DAY.plusHours(1), "1234");
        complete(ride, DAY.plusHours(1).plusMinutes(35));
        pay(ride, new CashPayment(), DAY.plusHours(1).plusMinutes(36), null, 0);
        System.out.println("Assigned next eligible captain: " + selected.getName());
    }

    private void lateCancellation() throws RideAppException {
        System.out.println("\nSCENARIO 4 — LATE CANCELLATION FEE CARRIED FORWARD");
        cancellationCustomer = customer("Late-cancel customer");
        Captain captain = captain("Cancellation captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Ride ride = rides.requestRide(cancellationCustomer, PICKUP, DROP, captain.getVehicle(),
                DAY.plusHours(2), "1234");
        rides.assignRide(ride, captain, DAY.plusHours(2).plusMinutes(1));
        rides.cancelRide(ride, PICKUP, DAY.plusHours(2).plusMinutes(3), "CUSTOMER_CANCELLED");
        System.out.println("Status: " + ride.getStatus() + " | fee due next ride: "
                + cancellationCustomer.getOutstandingFees());
    }

    private void customerNoShow() throws RideAppException {
        System.out.println("\nSCENARIO 5 — NO-SHOW AFTER FIVE-MINUTE WAIT");
        noShowCustomer = customer("No-show customer");
        Captain captain = captain("No-show captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Ride ride = rides.requestRide(noShowCustomer, PICKUP, DROP, captain.getVehicle(),
                DAY.plusHours(3), "1234");
        rides.assignRide(ride, captain, DAY.plusHours(3).plusMinutes(1));
        rides.captainArrived(ride, DAY.plusHours(3).plusMinutes(5));
        rides.noShow(ride, DAY.plusHours(3).plusMinutes(10));
        System.out.println("Status: " + ride.getStatus() + " | fee due next ride: "
                + noShowCustomer.getOutstandingFees());
    }

    private void otpScenarios() throws RideAppException {
        System.out.println("\nSCENARIO 6 — OTP RETRIES AND THIRD-FAILURE CANCELLATION");
        Customer customer = customer("OTP customer");
        customer.topUpWallet(Money.of(2000));
        Captain captain = captain("OTP captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Ride validRide = rides.requestRide(customer, PICKUP, DROP, captain.getVehicle(),
                DAY.plusHours(4), "1234");
        rides.assignRide(validRide, captain, DAY.plusHours(4).plusMinutes(1));
        rides.captainArrived(validRide, DAY.plusHours(4).plusMinutes(5));
        rides.verifyOtp(validRide, "0000", DAY.plusHours(4).plusMinutes(5));
        rides.verifyOtp(validRide, "1111", DAY.plusHours(4).plusMinutes(6));
        boolean verified = rides.verifyOtp(validRide, "1234", DAY.plusHours(4).plusMinutes(7));
        rides.startRide(validRide, DAY.plusHours(4).plusMinutes(8));
        complete(validRide, DAY.plusHours(4).plusMinutes(35));
        pay(validRide, new WalletPayment(customer), DAY.plusHours(4).plusMinutes(36), null, 0);
        System.out.println("Two wrong attempts then correct OTP: " + verified);

        Ride failedRide = rides.requestRide(customer, PICKUP, DROP, captain.getVehicle(),
                DAY.plusHours(5), "4321");
        rides.assignRide(failedRide, captain, DAY.plusHours(5).plusMinutes(1));
        rides.captainArrived(failedRide, DAY.plusHours(5).plusMinutes(5));
        rides.verifyOtp(failedRide, "0000", DAY.plusHours(5).plusMinutes(5));
        rides.verifyOtp(failedRide, "1111", DAY.plusHours(5).plusMinutes(6));
        rides.verifyOtp(failedRide, "2222", DAY.plusHours(5).plusMinutes(7));
        System.out.println("Three wrong attempts: " + failedRide.getStatus()
                + " | captain released: " + (captain.getStatus() == Captain.Status.AVAILABLE));
    }

    private void destinationScenarios() throws RideAppException {
        System.out.println("\nSCENARIO 7 — CHANGE DESTINATION AND END EARLY");
        Customer customer = customer("Destination customer");
        customer.topUpWallet(Money.of(2000));
        Captain captain = captain("Destination captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Ride changed = startRide(customer, captain, captain.getVehicle(), PICKUP, DROP,
                DAY.plusHours(6), "1234");
        rides.changeDestination(changed, ChennaiPlaces.CHROMEPET);
        complete(changed, DAY.plusHours(6).plusMinutes(25));
        pay(changed, new WalletPayment(customer), DAY.plusHours(6).plusMinutes(26), null, 0);
        System.out.println("Updated destination: " + changed.getDrop());

        Ride early = startRide(customer, captain, captain.getVehicle(), PICKUP, DROP,
                DAY.plusHours(7), "4321");
        rides.changeDestination(early, ChennaiPlaces.T_NAGAR);
        complete(early, DAY.plusHours(7).plusMinutes(12));
        pay(early, new WalletPayment(customer), DAY.plusHours(7).plusMinutes(13), null, 0);
        System.out.println("Early drop: " + early.getDrop() + " | " + early.getStatus());
    }

    private void pendingPaymentRetry() throws RideAppException {
        System.out.println("\nSCENARIO 8 — UPI OUTAGE, PAYMENT PENDING, CASH RETRY");
        Customer customer = customer("UPI outage customer");
        Captain captain = captain("UPI captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Ride ride = startRide(customer, captain, captain.getVehicle(), PICKUP, DROP,
                DAY.plusHours(8), "1234");
        complete(ride, DAY.plusHours(8).plusMinutes(35));
        FareReceipt receipt = rides.createFareReceipt(ride, DAY.plusHours(8).plusMinutes(35), 0, null);
        boolean paid = rides.collectPayment(ride, receipt, new UpiPayment(new Random(42), false),
                2, DAY.plusHours(8).plusMinutes(36));
        boolean bookingBlocked = false;
        try {
            rides.assertCanBook(customer);
        } catch (IllegalStateException exception) {
            bookingBlocked = true;
        }
        System.out.println("UPI result: " + ride.getStatus() + " | new booking blocked: " + bookingBlocked);
        boolean retried = rides.retryPayment(ride, new CashPayment(), 1, DAY.plusHours(8).plusMinutes(37));
        System.out.println("Cash retry: " + (retried ? ride.getStatus() : "FAILED"));
    }

    private void cashDuesMatching() throws RideAppException {
        System.out.println("\nSCENARIO 9 — CASH DUES CAP AND MATCHING FILTER");
        Captain highDues = captain("High-dues captain", new CabPremium(registration(), "Innova"),
                60, Money.ZERO);
        LocalDateTime time = DAY.withHour(14);
        int rideCount = 0;
        while (!highDues.getDuesOwed().isGreaterThan(Money.of(500)) && rideCount < 6) {
            Customer customer = customer("Cash customer " + rideCount);
            Ride ride = startRide(customer, highDues, highDues.getVehicle(), PICKUP, DROP,
                    time.plusMinutes(rideCount * 45L), "1234");
            complete(ride, time.plusMinutes(rideCount * 45L + 35));
            pay(ride, new CashPayment(), time.plusMinutes(rideCount * 45L + 36), null, 0);
            rideCount++;
        }

        Captain alternative = captain("Alternative captain",
                new CabPremium(registration(), "Innova"), 60, Money.ZERO);
        Captain selected = matching.requireCaptain(PICKUP, DROP, VehicleType.CAB_PREMIUM,
                true, List.of(highDues, alternative));
        System.out.println("High-dues captain owed " + highDues.getDuesOwed()
                + " after " + rideCount + " rides; selected: " + selected.getName());
    }

    private void nightCouponRide() throws RideAppException {
        System.out.println("\nSCENARIO 10 — NIGHT RIDE WITH FIRSTRIDE");
        Customer customer = customer("Night customer");
        customer.topUpWallet(Money.of(2000));
        Captain captain = captain("Night captain", new CabPremium(registration(), "Innova"), 60, Money.ZERO);
        LocalDateTime time = DAY.withHour(23).withMinute(30);
        Ride ride = startRide(customer, captain, captain.getVehicle(), PICKUP, DROP, time, "1234");
        complete(ride, time.plusMinutes(40));
        FareReceipt receipt = rides.createFareReceipt(ride, time.plusMinutes(40), 0, "FIRSTRIDE");
        pay(ride, new WalletPayment(customer), time.plusMinutes(41), receipt);
        System.out.println("Night fee: " + receipt.getNight() + " | coupon: "
                + receipt.getDiscount() + " | " + ride.getStatus());
    }

    private void ratingsAndLeaderboard() {
        System.out.println("\nSCENARIO 11 — RATINGS, LEADERBOARD AND FLAGGED CAPTAINS");
        Captain lowRated = captain("Flagged captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        Captain topRated = captain("Top-rated captain", new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        lowRated.receiveRating(1);
        lowRated.receiveRating(2);
        lowRated.receiveRating(1);
        topRated.receiveRating(5);
        topRated.receiveRating(5);
        LeaderboardService leaderboard = new LeaderboardService();
        System.out.println("Leaderboard: " + leaderboard.getTopCaptains(List.of(lowRated, topRated), 2));
        System.out.println("Flagged captains: " + leaderboard.getFlaggedCaptains(List.of(lowRated, topRated)));
    }

    private void endOfDayBooks() throws RideAppException {
        settleCancellationFees(cancellationCustomer, "Late-cancel fee settlement", DAY.plusHours(12));
        settleCancellationFees(noShowCustomer, "No-show fee settlement", DAY.plusHours(13));
        System.out.println("\nSCENARIO 12 — END-OF-DAY EARNINGS");
        earnings.getAllEarnings().forEach((captainId, amount) ->
                System.out.println(captainId + " captain earnings: " + amount));
        System.out.println("Platform commission: " + earnings.getPlatformCommission());
        System.out.println("GST collected: " + earnings.getTaxCollected());
        System.out.println("Total customer collections: " + earnings.getCustomerCollections());
        System.out.println("Books balanced: " + earnings.getBooksStatus());
    }

    private void settleCancellationFees(Customer customer, String name, LocalDateTime time)
            throws RideAppException {
        if (customer == null || customer.getOutstandingFees().isZero()) return;
        Captain captain = captain(name, new CabEconomy(registration(), "Dzire"), 60, Money.ZERO);
        customer.topUpWallet(Money.of(1000));
        Ride ride = startRide(customer, captain, captain.getVehicle(), PICKUP, DROP, time, "9876");
        complete(ride, time.plusMinutes(35));
        pay(ride, new WalletPayment(customer), time.plusMinutes(36), null, 0);
    }

    private Ride startRide(Customer customer, Captain captain, Vehicle vehicle,
                           Location pickup, Location drop, LocalDateTime time, String otp)
            throws RideAppException {
        Ride ride = rides.requestRide(customer, pickup, drop, vehicle, time, otp);
        rides.assignRide(ride, captain, time.plusMinutes(1));
        rides.captainArrived(ride, time.plusMinutes(8));
        if (!rides.verifyOtp(ride, otp, time.plusMinutes(8))) {
            throw new IllegalStateException("Correct OTP was rejected");
        }
        rides.startRide(ride, time.plusMinutes(9));
        return ride;
    }

    private void complete(Ride ride, LocalDateTime time) {
        rides.completeRide(ride, time);
    }

    private void pay(Ride ride, com.ridehailing.model.payment.Payable payable,
                     LocalDateTime time, String couponCode, long waitingMinutes) {
        FareReceipt receipt = rides.createFareReceipt(ride, time, waitingMinutes, couponCode);
        pay(ride, payable, time, receipt);
    }

    private void pay(Ride ride, com.ridehailing.model.payment.Payable payable,
                     LocalDateTime time, FareReceipt receipt) {
        if (!rides.collectPayment(ride, receipt, payable, 1, time)) {
            throw new IllegalStateException("Payment unexpectedly failed for " + ride.getId());
        }
    }

    private static Customer customer(String name) {
        int phone = nextPhone++;
        return new Customer(name, String.format("+91 90000 %05d", phone),
                "rider" + phone + "@okbank", PICKUP);
    }

    private static Captain captain(String name, Vehicle vehicle, double maxTripKm, Money dues) {
        int phone = nextPhone++;
        Captain captain = new Captain(name, String.format("+91 90000 %05d", phone),
                vehicle, PICKUP, maxTripKm, dues);
        captain.verifyKyc();
        captain.goOnline();
        return captain;
    }

    private static Vehicle vehicle(VehicleType type) {
        String registration = registration();
        return switch (type) {
            case BIKE -> new com.ridehailing.model.vehicle.Bike(registration, "Bike");
            case AUTO -> new com.ridehailing.model.vehicle.Auto(registration, "Auto");
            case CAB_ECONOMY -> new CabEconomy(registration, "Economy");
            case CAB_PREMIUM -> new CabPremium(registration, "Premium");
        };
    }

    private static String registration() {
        return "TN-09-AB-" + String.format("%04d", nextRegistration++);
    }

}
