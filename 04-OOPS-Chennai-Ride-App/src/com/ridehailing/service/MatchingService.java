package com.ridehailing.service;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.exception.NoEligibleCaptainException;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.vehicle.VehicleType;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class MatchingService {
    public static final int MAX_REJECTIONS = 3;
    public static final double MAX_CASH_DUES = 500.0;
    public static final double MIN_RATING = 3.0;

    public Captain findNearest(Location pickup, List<Captain> captains) {
        requireInputs(pickup, captains);
        return captains.stream()
                .filter(c -> c != null && c.getStatus() == Captain.Status.AVAILABLE)
                .filter(c -> c.getLocation().distanceTo(pickup) <= c.getMaxPreferredTripKm())
                .min(Comparator.comparingDouble((Captain c) -> c.getLocation().distanceTo(pickup))
                        .thenComparing(Captain::getId))
                .orElse(null);
    }

    public Captain findNearest(Location pickup, Location drop, VehicleType type,
                               boolean cashRide, List<Captain> captains) {
        requireInputs(pickup, captains);
        if (drop == null || type == null) throw new IllegalArgumentException("Drop and vehicle type are required");
        return captains.stream()
                .filter(c -> eligibilityFailure(c, pickup, drop, type, cashRide) == null)
                .min(Comparator.comparingDouble((Captain c) -> c.getLocation().distanceTo(pickup))
                        .thenComparing(Captain::getId))
                .orElse(null);
    }

    public Captain requireCaptain(Location pickup, Location drop, VehicleType type,
                                  boolean cashRide, List<Captain> captains)
            throws NoEligibleCaptainException {
        Captain captain = findNearest(pickup, drop, type, cashRide, captains);
        if (captain == null) throw new NoEligibleCaptainException("No eligible captain is available");
        return captain;
    }

    public Captain findNext(Location pickup, List<Captain> captains,
                            Set<String> rejectedCaptainIds) {
        requireInputs(pickup, captains);
        if (rejectedCaptainIds == null) throw new IllegalArgumentException("Rejected captain IDs are required");
        if (rejectedCaptainIds.size() >= MAX_REJECTIONS) return null;
        return captains.stream()
                .filter(c -> c != null && !rejectedCaptainIds.contains(c.getId()))
                .filter(c -> c.getStatus() == Captain.Status.AVAILABLE)
                .filter(c -> c.getLocation().distanceTo(pickup) <= c.getMaxPreferredTripKm())
                .min(Comparator.comparingDouble((Captain c) -> c.getLocation().distanceTo(pickup))
                        .thenComparing(Captain::getId))
                .orElse(null);
    }

    public Captain findNext(Location pickup, Location drop, VehicleType type, boolean cashRide,
                            List<Captain> captains, Set<String> rejectedCaptainIds) {
        requireInputs(pickup, captains);
        if (drop == null || type == null || rejectedCaptainIds == null) {
            throw new IllegalArgumentException("Drop, vehicle type and rejected IDs are required");
        }
        if (rejectedCaptainIds.size() >= MAX_REJECTIONS) return null;
        return captains.stream()
                .filter(c -> c != null && !rejectedCaptainIds.contains(c.getId()))
                .filter(c -> eligibilityFailure(c, pickup, drop, type, cashRide) == null)
                .min(Comparator.comparingDouble((Captain c) -> c.getLocation().distanceTo(pickup))
                        .thenComparing(Captain::getId))
                .orElse(null);
    }

    public String eligibilityFailure(Captain captain, Location pickup, Location drop,
                                     VehicleType requestedType, boolean cashRide) {
        if (captain == null) return "CAPTAIN_MISSING";
        if (pickup == null || drop == null || requestedType == null) {
            throw new IllegalArgumentException("Pickup, drop and vehicle type are required");
        }
        if (!ServiceArea.contains(pickup) || !ServiceArea.contains(drop)) return "OUTSIDE_SERVICE_AREA";
        if (captain.getStatus() != Captain.Status.AVAILABLE) return "CAPTAIN_UNAVAILABLE";
        if (captain.isFlagged()) return "CAPTAIN_FLAGGED";
        if (captain.getVehicle().getType() != requestedType) return "VEHICLE_TYPE_MISMATCH";
        if (pickup.distanceTo(drop) > captain.getMaxPreferredTripKm()) return "TRIP_TOO_LONG";
        if (cashRide && captain.getDuesOwed().isGreaterThan(com.ridehailing.model.common.Money.of(500))) {
            return "CASH_DUES_OVER_LIMIT";
        }
        if (captain.getRatingCount() >= 3 && captain.getAverageRating() < MIN_RATING) {
            return "RATING_BELOW_MINIMUM";
        }
        return null;
    }

    private static void requireInputs(Location pickup, List<Captain> captains) {
        if (pickup == null || captains == null) throw new IllegalArgumentException("Pickup and captains are required");
    }
}
