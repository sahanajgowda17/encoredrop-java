package encoredrop.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Concert or large crowd event that activates EncoreDrop drop-only buses.
 */
public class Event {
    private final String id;
    private final String title;
    private final String artist;
    private final String category;
    private final String venue;
    private final String pickupGate;
    private final String date;
    private final String endTime;
    private final double expectedSurge;
    private final String gradient;
    private final List<TicketTier> ticketTiers;
    private final List<ShuttleRoute> routes;

    public Event(String id, String title, String artist, String category,
                 String venue, String pickupGate, String date, String endTime,
                 double expectedSurge, String gradient,
                 List<TicketTier> ticketTiers, List<ShuttleRoute> routes) {
        this.id = id;
        this.title = title;
        this.artist = artist;
        this.category = category;
        this.venue = venue;
        this.pickupGate = pickupGate;
        this.date = date;
        this.endTime = endTime;
        this.expectedSurge = expectedSurge;
        this.gradient = gradient;
        this.ticketTiers = new ArrayList<>(ticketTiers);
        this.routes = new ArrayList<>(routes);
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public String getArtist() { return artist; }
    public String getCategory() { return category; }
    public String getVenue() { return venue; }
    public String getPickupGate() { return pickupGate; }
    public String getDate() { return date; }
    public String getEndTime() { return endTime; }
    public double getExpectedSurge() { return expectedSurge; }
    public String getGradient() { return gradient; }
    public List<TicketTier> getTicketTiers() { return ticketTiers; }
    public List<ShuttleRoute> getRoutes() { return routes; }

    public List<String> getUniqueHubIds() {
        Set<String> set = new LinkedHashSet<>();
        for (ShuttleRoute r : routes) set.add(r.getHubId());
        return new ArrayList<>(set);
    }

    public ShuttleRoute findRoute(String routeId) {
        for (ShuttleRoute r : routes) {
            if (r.getId().equals(routeId)) return r;
        }
        return null;
    }

    public List<ShuttleRoute> findRoutesForHub(String hubId) {
        List<ShuttleRoute> list = new ArrayList<>();
        for (ShuttleRoute r : routes) {
            if (r.getHubId().equals(hubId)) list.add(r);
        }
        return list;
    }

    public TicketTier findTier(String tierId) {
        for (TicketTier t : ticketTiers) {
            if (t.getId().equals(tierId)) return t;
        }
        return ticketTiers.isEmpty() ? null : ticketTiers.get(0);
    }
}
