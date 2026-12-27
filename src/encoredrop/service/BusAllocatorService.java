package encoredrop.service;

import encoredrop.model.ShuttleRoute;

/**
 * Calculates required 40-seat buses per wave and flags low-demand routes for merging.
 */
public final class BusAllocatorService {

    public static final int BUS_CAPACITY = 40;
    public static final int LOW_DEMAND_THRESHOLD = 10;

    private BusAllocatorService() {}

    public static int calculateBusesNeeded(ShuttleRoute route) {
        return Math.max(1, (int) Math.ceil(route.getTotalBookedCount() / (double) BUS_CAPACITY));
    }

    public static int getTotalCapacity(ShuttleRoute route) {
        return calculateBusesNeeded(route) * BUS_CAPACITY;
    }

    public static int getAvailableOnCurrentBus(ShuttleRoute route) {
        return Math.max(0, BUS_CAPACITY - route.getBookedSeats().size());
    }

    public static int getUtilizationPct(ShuttleRoute route) {
        int cap = getTotalCapacity(route);
        return Math.min(100, (int) Math.round((route.getTotalBookedCount() * 100.0) / cap));
    }

    public static boolean isLowDemand(ShuttleRoute route) {
        return route.getTotalBookedCount() < LOW_DEMAND_THRESHOLD;
    }

    public static String getStatusLabel(ShuttleRoute route) {
        int booked = route.getTotalBookedCount();
        int cap = getTotalCapacity(route);
        int buses = calculateBusesNeeded(route);
        if (booked >= cap) return "Sold Out";
        if (booked < LOW_DEMAND_THRESHOLD) return "Low Demand (Merge)";
        if (buses > 1) return "Extra Bus (" + buses + ")";
        if (getUtilizationPct(route) >= 80) return "Filling Fast";
        return "On Track";
    }

    public static String getStatusTone(ShuttleRoute route) {
        int booked = route.getTotalBookedCount();
        int cap = getTotalCapacity(route);
        int buses = calculateBusesNeeded(route);
        if (booked >= cap) return "danger";
        if (booked < LOW_DEMAND_THRESHOLD) return "neutral";
        if (buses > 1 || getUtilizationPct(route) >= 80) return "amber";
        return "emerald";
    }
}
