package encoredrop.service;

import encoredrop.model.Booking;
import encoredrop.model.DropHub;
import encoredrop.model.Event;
import encoredrop.model.ShuttleRoute;
import encoredrop.model.TicketTier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Thread-safe core booking service using synchronized locks to prevent double-booking.
 */
public class BookingService {

    public static final int MAX_SEATS_PER_BOOKING = 6;
    private static final String[] EVENT_GRADIENTS = new String[] {
        "linear-gradient(135deg, #431407 0%, #c2410c 55%, #f59e0b 100%)",
        "linear-gradient(135deg, #064e3b 0%, #0f766e 55%, #2dd4bf 100%)",
        "linear-gradient(135deg, #1e1b4b 0%, #6d28d9 55%, #a78bfa 100%)"
    };

    private final Random random = new Random();
    private List<DropHub> hubs;
    private List<Event> events;
    private List<Booking> bookings;

    public BookingService() {
        reset();
    }

    public synchronized void reset() {
        this.hubs = new ArrayList<>(SeedData.createHubs());
        this.events = new ArrayList<>(SeedData.createEvents());
        this.bookings = new ArrayList<>(SeedData.createBookings(this.events));
    }

    public synchronized List<DropHub> getHubs() { return new ArrayList<>(hubs); }
    public synchronized List<Event> getEvents() { return new ArrayList<>(events); }
    public synchronized List<Booking> getBookings() { return new ArrayList<>(bookings); }

    public synchronized DropHub findHub(String hubId) {
        for (DropHub h : hubs) if (h.getId().equals(hubId)) return h;
        return null;
    }

    public synchronized Event findEvent(String eventId) {
        for (Event e : events) if (e.getId().equals(eventId)) return e;
        return null;
    }

    public synchronized Booking findBooking(String bookingId) {
        for (Booking b : bookings) if (b.getBookingId().equals(bookingId)) return b;
        return null;
    }

    public synchronized Booking createBooking(
            String eventId, String routeId, String tierId,
            boolean bundleConcert, List<Integer> requestedSeats,
            String passengerName, String phone, String email,
            String concertTicketRef, String paymentMethod) {

        Event event = findEvent(eventId);
        if (event == null) throw new IllegalArgumentException("Event not found.");
        ShuttleRoute route = event.findRoute(routeId);
        if (route == null) throw new IllegalArgumentException("Please select an available departure wave.");
        DropHub hub = findHub(route.getHubId());
        if (hub == null) throw new IllegalArgumentException("Drop-off hub not found.");
        if (passengerName == null || passengerName.trim().isEmpty()) {
            throw new IllegalArgumentException("Please enter passenger full name.");
        }
        if (phone == null || phone.replaceAll("\\D", "").length() < 8) {
            throw new IllegalArgumentException("Please enter a valid mobile number.");
        }
        if (requestedSeats == null || requestedSeats.isEmpty()) {
            throw new IllegalArgumentException("Please select at least 1 bus seat.");
        }
        if (requestedSeats.size() > MAX_SEATS_PER_BOOKING) {
            throw new IllegalArgumentException("You can select up to " + MAX_SEATS_PER_BOOKING + " seats per booking.");
        }

        for (Integer seat : requestedSeats) {
            if (seat < 1 || seat > BusAllocatorService.BUS_CAPACITY) {
                throw new IllegalArgumentException("Invalid seat number: " + seat);
            }
            if (route.getBookedSeats().contains(seat)) {
                throw new IllegalStateException("Seat " + seat + " is already booked. Please choose another seat.");
            }
        }

        List<Integer> seats = new ArrayList<>(requestedSeats);
        Collections.sort(seats);
        route.bookSeats(seats);

        TicketTier tier = event.findTier(tierId);
        int count = seats.size();
        int concertTotal = (bundleConcert && tier != null) ? tier.getPrice() * count : 0;
        int shuttleTotal = hub.getBaseFare() * count;
        int grandTotal = concertTotal + shuttleTotal;
        int savings = PricingEngine.estimateSavingsForBooking(hub, event.getExpectedSurge(), count);

        String bookingId;
        do {
            bookingId = "ED-" + (1000 + random.nextInt(9000));
        } while (findBooking(bookingId) != null);

        Booking booking = new Booking(
            bookingId, event.getId(), event.getTitle(), event.getVenue(),
            event.getPickupGate(), event.getDate(), route.getId(), hub.getId(),
            hub.getName(), hub.getLandmark(), hub.getAutoStand(), route.getWaveTime(),
            route.getWaveLabel(), seats, bundleConcert,
            bundleConcert && tier != null ? tier.getName() : null,
            (!bundleConcert && concertTicketRef != null && !concertTicketRef.trim().isEmpty()) ? concertTicketRef.trim() : null,
            concertTotal, hub.getBaseFare(), shuttleTotal, grandTotal, savings,
            passengerName.trim(), phone.trim(), email == null ? "" : email.trim(),
            (paymentMethod == null || paymentMethod.trim().isEmpty()) ? "UPI" : paymentMethod.trim(),
            "Confirmed", false
        );

        bookings.add(0, booking);
        return booking;
    }

    public synchronized Booking cancelBooking(String bookingId) {
        Booking booking = findBooking(bookingId);
        if (booking == null) throw new IllegalArgumentException("Booking not found.");
        if (!"Cancelled".equals(booking.getStatus())) {
            booking.setStatus("Cancelled");
            Event event = findEvent(booking.getEventId());
            if (event != null) {
                ShuttleRoute route = event.findRoute(booking.getRouteId());
                if (route != null) route.releaseSeats(booking.getSeats());
            }
        }
        return booking;
    }

    public synchronized Booking toggleCheckIn(String bookingId) {
        Booking booking = findBooking(bookingId);
        if (booking == null) throw new IllegalArgumentException("Booking not found.");
        if ("Cancelled".equals(booking.getStatus())) {
            throw new IllegalStateException("Cannot check in a cancelled booking.");
        }
        booking.setCheckedIn(!booking.isCheckedIn());
        return booking;
    }

    public synchronized Event createEvent(
            String title, String venue, String pickupGate, String date,
            String endTime, String category, double expectedSurge, List<String> hubIds) {

        if (title == null || title.trim().isEmpty()
                || venue == null || venue.trim().isEmpty()
                || pickupGate == null || pickupGate.trim().isEmpty()
                || date == null || date.trim().isEmpty()) {
            throw new IllegalArgumentException("All event fields are required.");
        }
        if (hubIds == null || hubIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one drop-off hub.");
        }

        String evId = "ev-" + System.currentTimeMillis();
        String safeEnd = (endTime == null || !endTime.contains(":")) ? "22:00" : endTime.trim();
        List<ShuttleRoute> routes = new ArrayList<>();

        for (String hubId : hubIds) {
            if (findHub(hubId) == null) continue;
            routes.add(new ShuttleRoute(evId + "-" + hubId + "-1", hubId,
                addMinutes(safeEnd, 15), "Wave 1 (+15 min)", Collections.emptyList(), 0));
            routes.add(new ShuttleRoute(evId + "-" + hubId + "-2", hubId,
                addMinutes(safeEnd, 35), "Wave 2 (+35 min)", Collections.emptyList(), 0));
        }

        if (routes.isEmpty()) throw new IllegalArgumentException("No valid drop-off hubs selected.");

        Event event = new Event(
            evId, title.trim(), "Featured Live Lineup",
            (category == null || category.trim().isEmpty()) ? "Concert" : category.trim(),
            venue.trim(), pickupGate.trim(), date.trim(), safeEnd,
            expectedSurge > 1.0 ? expectedSurge : 2.8,
            EVENT_GRADIENTS[events.size() % EVENT_GRADIENTS.length],
            Arrays.asList(
                new TicketTier("ga", "General Pass", 999),
                new TicketTier("fan", "Fan Pit", 1999),
                new TicketTier("vip", "VIP Lounge", 3499)
            ),
            routes
        );
        events.add(0, event);
        return event;
    }

    private String addMinutes(String hhmm, int minsToAdd) {
        String[] parts = hhmm.split(":");
        int h = Integer.parseInt(parts[0].trim());
        int m = Integer.parseInt(parts[1].trim());
        int total = (h * 60 + m + minsToAdd) % (24 * 60);
        return String.format("%02d:%02d", total / 60, total % 60);
    }
}
