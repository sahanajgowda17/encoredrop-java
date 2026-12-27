package encoredrop.service;

import encoredrop.model.DropHub;

/**
 * Compares surge-priced ride-hailing cabs against flat EncoreDrop shuttle fares.
 */
public final class PricingEngine {

    private PricingEngine() {}

    public static int estimateSurgeCabTotal(DropHub hub, double surgeMultiplier, int passengerCount) {
        int cabsNeeded = (int) Math.ceil(passengerCount / 4.0);
        return (int) Math.round(hub.getBaseCabFare() * surgeMultiplier * cabsNeeded);
    }

    public static int estimateShuttleWithAuto(DropHub hub, int passengerCount, int autoFarePerRide) {
        int autosNeeded = (int) Math.ceil(passengerCount / 3.0);
        return (hub.getBaseFare() * passengerCount) + (autoFarePerRide * autosNeeded);
    }

    public static int estimateSavingsForBooking(DropHub hub, double surgeMultiplier, int seatCount) {
        int cabFare = estimateSurgeCabTotal(hub, surgeMultiplier, seatCount);
        int shuttleFare = hub.getBaseFare() * seatCount;
        return Math.max(0, cabFare - shuttleFare);
    }
}
