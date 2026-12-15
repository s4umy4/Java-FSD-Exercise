package com.ridehailing.check;

import com.ridehailing.model.common.ChennaiPlaces;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.payment.CashPayment;
import com.ridehailing.model.payment.UpiPayment;
import com.ridehailing.model.payment.WalletPayment;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Auto;
import com.ridehailing.model.vehicle.Bike;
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

public final class SelfCheck {
    private static int pass;
    private static int fail;
    private static int nextIdentity = 1;
    private static final LocalDateTime TIME = LocalDateTime.of(2026, 12, 10, 9, 10);

    private SelfCheck() {}

    public static void main(String[] args) throws Exception {
        moneyChecks();
        locationAndVehicleChecks();
        userAndLeaderboardChecks();
        matchingChecks();
        lifecycleAndPaymentChecks();
        earningsAndNotificationChecks();
        System.out.println("RESULT: " + pass + " PASS, " + fail + " FAIL");
        if (pass + fail < 25) throw new IllegalStateException("SelfCheck must contain at least 25 checks");
        if (fail > 0) System.exit(1);
    }

    private static void moneyChecks() {
        check("Money HALF_UP rounding", Money.of("10.005").equals(Money.of("10.01")));
        expectIllegalArgument("Negative money rejected", () -> Money.of(10).minus(Money.of(20)));
        expectIllegalArgument("Null decimal rejected", () -> Money.of((java.math.BigDecimal) null));
        expectIllegalArgument("Negative percentage rejected", () -> Money.of(10).percent(-1));
        check("Money addition", Money.of("1.20").plus(Money.of("2.30")).equals(Money.of("3.50")));
        check("Money comparison", Money.of("3.50").isGreaterThan(Money.of("3.49")));
    }

    private static void locationAndVehicleChecks() {
        check("Egmore to Tambaram distance is positive",
                ChennaiPlaces.EGMORE.distanceTo(ChennaiPlaces.TAMBARAM) > 10);
        expectIllegalArgument("NaN coordinates rejected",
                () -> new Location("Invalid", Double.NaN, 80.0));
        check("Service area contains Egmore", ServiceArea.contains(ChennaiPlaces.EGMORE));
        check("Null location is outside service area", !ServiceArea.contains(null));
        expectIllegalArgument("Out-of-area trip rejected", () -> ServiceArea.validate(
                ChennaiPlaces.EGMORE, new Location("Outside", 13.5, 80.2)));
        check("Bike minimum fare", new Bike(registration(), "Splendor")
                .calculateBaseFare(1, 3).equals(Money.of(25)));
        check("Cab Economy fare calculation", new CabEconomy(registration(), "Dzire")
                .calculateBaseFare(10, 25).equals(Money.of("227.50")));
        expectIllegalArgument("Negative distance rejected",
                () -> new Bike(registration(), "Splendor").calculateBaseFare(-1, 2));
        check("Travel time is positive", new Auto(registration(), "RE")
                .travelMinutes(5, false, false) > 0);
        expectIllegalArgument("Non-TN registration rejected", () -> new Bike("KA-01-AB-1234", "Wrong"));
        check("Peak congestion affects travel time", new CabEconomy(registration(), "Dzire")
                .travelMinutes(10, true, true) > new CabEconomy(registration(), "Dzire")
                        .travelMinutes(10, true, false));
    }

    private static void userAndLeaderboardChecks() {
        Captain captain = new Captain("Test captain", phone(), new Bike(registration(), "Splendor"),
                ChennaiPlaces.EGMORE, 60, Money.ZERO);
        check("Captain starts with pending KYC", captain.getStatus() == Captain.Status.KYC_PENDING);
        expectIllegalState("Captain cannot go online before KYC", captain::goOnline);
        captain.verifyKyc();
        captain.goOnline();
        check("KYC captain can go online", captain.getStatus() == Captain.Status.AVAILABLE);
        expectIllegalArgument("Non-positive preferred range rejected", () ->
                new Captain("Bad range", phone(), new Bike(registration(), "Bike"),
                        ChennaiPlaces.EGMORE, 0));
        Customer customer = customer();
        customer.topUpWallet(Money.of(100));
        customer.debitWallet(Money.of(35));
        check("Wallet debit updates balance", customer.getWalletBalance().equals(Money.of(65)));
        check("Wallet payment fails without charging insufficient funds",
                !new WalletPayment(customer).pay(Money.of(100))
                        && customer.getWalletBalance().equals(Money.of(65)));
        expectIllegalArgument("Invalid rating rejected", () -> captain.receiveRating(6));

        Captain lowerRated = captain(new Auto(registration(), "RE"), ChennaiPlaces.T_NAGAR, 60, Money.ZERO);
        lowerRated.receiveRating(3);
        Captain topRated = captain(new CabPremium(registration(), "Innova"), ChennaiPlaces.EGMORE, 60, Money.ZERO);
        topRated.receiveRating(5);
        LeaderboardService leaderboard = new LeaderboardService();
        List<Captain> top = leaderboard.getTopCaptains(List.of(lowerRated, topRated), 1);
        check("Leaderboard sorts and limits by rating", top.size() == 1 && top.get(0).equals(topRated));
        expectIllegalArgument("Leaderboard rejects non-positive limit",
                () -> leaderboard.getTopCaptains(List.of(topRated), 0));
        lowerRated.receiveRating(1);
        lowerRated.receiveRating(2);
        check("Low-rated captain is flagged", lowerRated.isFlagged());
        check("Flagged-captain report contains flagged captain",
                leaderboard.getFlaggedCaptains(List.of(lowerRated, topRated)).contains(lowerRated));
    }

    private static void matchingChecks() {
        MatchingService matching = new MatchingService();
        Captain farTrip = captain(new CabEconomy(registration(), "Dzire"), ChennaiPlaces.EGMORE, 5, Money.ZERO);
        Captain correctType = captain(new CabEconomy(registration(), "Dzire"), ChennaiPlaces.T_NAGAR, 60, Money.ZERO);
        check("Long-trip captain is rejected", "TRIP_TOO_LONG".equals(matching.eligibilityFailure(
                farTrip, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM, VehicleType.CAB_ECONOMY, false)));
        check("Nearest eligible matching selects a compatible captain",
                matching.findNearest(ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                        VehicleType.CAB_ECONOMY, false, List.of(farTrip, correctType)) == correctType);
        check("Vehicle-type mismatch is rejected", matching.findNearest(ChennaiPlaces.EGMORE,
                ChennaiPlaces.TAMBARAM, VehicleType.BIKE, false, List.of(correctType)) == null);
        Captain cashCaptain = captain(new CabPremium(registration(), "Innova"), ChennaiPlaces.EGMORE,
                60, Money.of(501));
        check("Cash captain with dues over threshold is skipped", matching.findNearest(ChennaiPlaces.EGMORE,
                ChennaiPlaces.TAMBARAM, VehicleType.CAB_PREMIUM, true, List.of(cashCaptain)) == null);
        check("Cash captain exactly at threshold remains eligible",
                matching.findNearest(ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                        VehicleType.CAB_PREMIUM, true, List.of(captain(
                                new CabPremium(registration(), "Innova"), ChennaiPlaces.EGMORE,
                                60, Money.of(500)))) != null);
        check("Dispatch stops after three rejections", matching.findNext(ChennaiPlaces.EGMORE,
                ChennaiPlaces.TAMBARAM, VehicleType.CAB_ECONOMY, false, List.of(correctType),
                java.util.Set.of("CAP-1", "CAP-2", "CAP-3")) == null);
    }

    private static void lifecycleAndPaymentChecks() throws Exception {
        RideService service = new RideService();
        Customer customer = customer();
        customer.topUpWallet(Money.of(2000));
        Captain captain = captain(new CabEconomy(registration(), "Dzire"), ChennaiPlaces.EGMORE, 60, Money.ZERO);
        Ride ride = service.requestRide(customer, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                captain.getVehicle(), TIME, "1234");
        service.assignRide(ride, captain, TIME.plusMinutes(1));
        service.captainArrived(ride, TIME.plusMinutes(5));
        expectIllegalState("Ride cannot start before OTP verification",
                () -> service.startRide(ride, TIME.plusMinutes(6)));
        check("Correct OTP succeeds", service.verifyOtp(ride, "1234", TIME.plusMinutes(6)));
        service.startRide(ride, TIME.plusMinutes(7));
        service.changeDestination(ride, ChennaiPlaces.CHROMEPET);
        service.completeRide(ride, TIME.plusMinutes(20));
        check("Destination can change during active trip", ride.getDrop().equals(ChennaiPlaces.CHROMEPET));
        FareReceipt receipt = service.createFareReceipt(ride, TIME.plusMinutes(20), 5, "FIRSTRIDE");
        check("Waiting is free for three minutes", receipt.getWaiting().equals(Money.of(2)));
        check("First-ride coupon is capped at ₹50", receipt.getDiscount().equals(Money.of(50)));
        check("Receipt total includes tax and previous fees",
                receipt.getTotal().equals(receipt.getTaxableAmount()
                        .plus(receipt.getPreviousFees()).plus(receipt.getGst())));
        check("Wallet payment settles ride", service.collectPayment(ride, receipt,
                new WalletPayment(customer), 1, TIME.plusMinutes(21)) && ride.getStatus() == RideStatus.PAID);
        check("Successful ride is recorded in customer history", customer.getRideHistory().contains(ride.getId()));
        Ride laterRide = service.requestRide(customer, ChennaiPlaces.EGMORE, ChennaiPlaces.T_NAGAR,
                captain.getVehicle(), TIME.plusHours(1), "5678");
        service.assignRide(laterRide, captain, TIME.plusHours(1).plusMinutes(1));
        service.captainArrived(laterRide, TIME.plusHours(1).plusMinutes(2));
        service.verifyOtp(laterRide, "5678", TIME.plusHours(1).plusMinutes(2));
        service.startRide(laterRide, TIME.plusHours(1).plusMinutes(3));
        service.completeRide(laterRide, TIME.plusHours(1).plusMinutes(15));
        expectIllegalState("First-ride coupon cannot be reused",
                () -> service.createFareReceipt(laterRide, TIME.plusHours(1).plusMinutes(15), 0, "FIRSTRIDE"));

        Customer noShowCustomer = customer();
        Captain noShowCaptain = captain(new CabEconomy(registration(), "Dzire"),
                ChennaiPlaces.EGMORE, 60, Money.ZERO);
        Ride noShow = service.requestRide(noShowCustomer, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                noShowCaptain.getVehicle(), TIME.plusHours(1), "4321");
        service.assignRide(noShow, noShowCaptain, TIME.plusHours(1).plusMinutes(1));
        service.captainArrived(noShow, TIME.plusHours(1).plusMinutes(2));
        expectIllegalState("No-show cannot be recorded before five minutes",
                () -> service.noShow(noShow, TIME.plusHours(1).plusMinutes(6)));
        service.noShow(noShow, TIME.plusHours(1).plusMinutes(7));
        check("Five-minute no-show cancels and adds fee",
                noShow.getStatus() == RideStatus.CANCELLED
                        && noShowCustomer.getOutstandingFees().equals(RideService.NO_SHOW_FEE));

        Customer failedOtpCustomer = customer();
        Captain otpCaptain = captain(new Bike(registration(), "Bike"), ChennaiPlaces.EGMORE, 60, Money.ZERO);
        Ride failedOtp = service.requestRide(failedOtpCustomer, ChennaiPlaces.EGMORE,
                ChennaiPlaces.T_NAGAR, otpCaptain.getVehicle(), TIME.plusHours(2), "9876");
        service.assignRide(failedOtp, otpCaptain, TIME.plusHours(2).plusMinutes(1));
        service.captainArrived(failedOtp, TIME.plusHours(2).plusMinutes(2));
        service.verifyOtp(failedOtp, "0000", TIME.plusHours(2).plusMinutes(2));
        service.verifyOtp(failedOtp, "1111", TIME.plusHours(2).plusMinutes(3));
        service.verifyOtp(failedOtp, "2222", TIME.plusHours(2).plusMinutes(4));
        check("Third wrong OTP cancels ride and releases captain",
                failedOtp.getStatus() == RideStatus.CANCELLED
                        && otpCaptain.getStatus() == Captain.Status.AVAILABLE);

        Customer pendingCustomer = customer();
        Captain pendingCaptain = captain(new CabEconomy(registration(), "Dzire"),
                ChennaiPlaces.EGMORE, 60, Money.ZERO);
        Ride pending = service.requestRide(pendingCustomer, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                pendingCaptain.getVehicle(), TIME.plusHours(3), "4444");
        service.assignRide(pending, pendingCaptain, TIME.plusHours(3).plusMinutes(1));
        service.captainArrived(pending, TIME.plusHours(3).plusMinutes(2));
        service.verifyOtp(pending, "4444", TIME.plusHours(3).plusMinutes(2));
        service.startRide(pending, TIME.plusHours(3).plusMinutes(3));
        service.completeRide(pending, TIME.plusHours(3).plusMinutes(20));
        FareReceipt pendingReceipt = service.createFareReceipt(pending, TIME.plusHours(3).plusMinutes(20),
                0, null);
        check("UPI outage moves completed ride to payment pending",
                !service.collectPayment(pending, pendingReceipt,
                        new UpiPayment(new Random(1), false), 2, TIME.plusHours(3).plusMinutes(21))
                        && pending.getStatus() == RideStatus.PAYMENT_PENDING);
        expectIllegalState("Pending payment blocks new bookings", () -> service.assertCanBook(pendingCustomer));
        check("Cash retry clears pending payment",
                service.retryPayment(pending, new CashPayment(), 1, TIME.plusHours(3).plusMinutes(22))
                        && pending.getStatus() == RideStatus.PAID
                        && !pendingCustomer.hasPaymentPending());
    }

    private static void earningsAndNotificationChecks() {
        EarningsService earnings = new EarningsService();
        Captain captain = captain(new CabEconomy(registration(), "Dzire"), ChennaiPlaces.EGMORE, 60, Money.ZERO);
        FareReceipt receipt = new FareService().receipt(captain.getVehicle(),
                ChennaiPlaces.EGMORE.distanceTo(ChennaiPlaces.T_NAGAR), 10,
                1.0, false, 0, Money.ZERO, Money.ZERO);
        earnings.recordPaidRide(captain, receipt, false);
        check("Captain receives earnings after commission",
                earnings.getEarnings(captain).isLessThan(receipt.getSubtotal()));
        check("Ledger records commission", earnings.getPlatformCommission().isGreaterThan(Money.ZERO));
        check("Books balance after a completed payment", earnings.areBooksBalanced());
        check("Books status is human-readable", "YES".equals(earnings.getBooksStatus()));
        NotificationService notifications = new NotificationService();
        notifications.notifyCustomer("CUS-1", "Ride assigned");
        check("Notification is logged", notifications.getNotifications().size() == 1);
        expectIllegalArgument("Empty notification is rejected", () -> notifications.broadcast(" "));
    }

    private static Customer customer() {
        int id = nextIdentity++;
        return new Customer("Customer " + id, phone(), "rider" + id + "@okbank", ChennaiPlaces.EGMORE);
    }

    private static Captain captain(Vehicle vehicle, Location location, double maxTripKm, Money dues) {
        Captain captain = new Captain("Captain " + nextIdentity, phone(), vehicle, location, maxTripKm, dues);
        nextIdentity++;
        captain.verifyKyc();
        captain.goOnline();
        return captain;
    }

    private static String phone() {
        return String.format("+91 90000 %05d", nextIdentity + 100);
    }

    private static String registration() {
        return "TN-09-AB-" + String.format("%04d", 1000 + nextIdentity++);
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            pass++;
            System.out.println("PASS " + name);
        } else {
            fail++;
            System.out.println("FAIL " + name);
        }
    }

    private static void expectIllegalArgument(String name, Runnable operation) {
        try {
            operation.run();
            check(name, false);
        } catch (IllegalArgumentException exception) {
            check(name, true);
        }
    }

    private static void expectIllegalState(String name, Runnable operation) {
        try {
            operation.run();
            check(name, false);
        } catch (IllegalStateException exception) {
            check(name, true);
        }
    }
}
