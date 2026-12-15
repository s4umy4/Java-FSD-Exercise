package com.ridehailing.app;

import com.ridehailing.model.exception.RideAppException;

public final class ChennaiRideApp {
    private ChennaiRideApp() {}

    public static void main(String[] args) {
        try {
            SimulatedDay.run();
        } catch (RideAppException exception) {
            System.err.println("Could not complete the simulated day: " + exception.getMessage());
            System.exit(1);
        }
    }
}
