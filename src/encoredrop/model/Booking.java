package encoredrop.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Confirmed or cancelled shuttle reservation / digital boarding pass.
 */
public class Booking {
    private final String bookingId;
    private final String eventId;
    private final String eventTitle;
    private final String venue;
    private final String pickupGate;
    private final String eventDate;
    private final String routeId;
    private final String hubId;
    private final String hubName;
    private final String landmark;
    private final String autoStand;
    private final String waveTime;
    private final String waveLabel;
    private final List<Integer> seats;
    private final boolean bundleConcert;
    private final String concertTier;
    private final String concertTicketRef;
    private final int concertTotal;
    private final int shuttleFarePerSeat;
    private final int shuttleTotal;
    private final int grandTotal;
    private final int estimatedSavings;
    private final String passengerName;
    private final String phone;
    private final String email;
    private final String paymentMethod;
    private String status;
    private boolean checkedIn;

    public Booking(String bookingId, String eventId, String eventTitle, String venue,
                   String pickupGate, String eventDate, String routeId, String hubId,
                   String hubName, String landmark, String autoStand, String waveTime,
                   String waveLabel, List<Integer> seats, boolean bundleConcert,
                   String concertTier, String concertTicketRef, int concertTotal,
                   int shuttleFarePerSeat, int shuttleTotal, int grandTotal,
                   int estimatedSavings, String passengerName, String phone,
                   String email, String paymentMethod, String status, boolean checkedIn) {
        this.bookingId = bookingId;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.venue = venue;
        this.pickupGate = pickupGate;
        this.eventDate = eventDate;
        this.routeId = routeId;
        this.hubId = hubId;
        this.hubName = hubName;
        this.landmark = landmark;
        this.autoStand = autoStand;
        this.waveTime = waveTime;
        this.waveLabel = waveLabel;
        this.seats = new ArrayList<>(seats);
        Collections.sort(this.seats);
        this.bundleConcert = bundleConcert;
        this.concertTier = concertTier;
        this.concertTicketRef = concertTicketRef;
        this.concertTotal = concertTotal;
        this.shuttleFarePerSeat = shuttleFarePerSeat;
        this.shuttleTotal = shuttleTotal;
        this.grandTotal = grandTotal;
        this.estimatedSavings = estimatedSavings;
        this.passengerName = passengerName;
        this.phone = phone;
        this.email = email;
        this.paymentMethod = paymentMethod;
        this.status = status;
        this.checkedIn = checkedIn;
    }

    public String getBookingId() { return bookingId; }
    public String getEventId() { return eventId; }
    public String getEventTitle() { return eventTitle; }
    public String getVenue() { return venue; }
    public String getPickupGate() { return pickupGate; }
    public String getEventDate() { return eventDate; }
    public String getRouteId() { return routeId; }
    public String getHubId() { return hubId; }
    public String getHubName() { return hubName; }
    public String getLandmark() { return landmark; }
    public String getAutoStand() { return autoStand; }
    public String getWaveTime() { return waveTime; }
    public String getWaveLabel() { return waveLabel; }
    public List<Integer> getSeats() { return seats; }
    public boolean isBundleConcert() { return bundleConcert; }
    public String getConcertTier() { return concertTier; }
    public String getConcertTicketRef() { return concertTicketRef; }
    public int getConcertTotal() { return concertTotal; }
    public int getShuttleFarePerSeat() { return shuttleFarePerSeat; }
    public int getShuttleTotal() { return shuttleTotal; }
    public int getGrandTotal() { return grandTotal; }
    public int getEstimatedSavings() { return estimatedSavings; }
    public String getPassengerName() { return passengerName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getStatus() { return status; }
    public boolean isCheckedIn() { return checkedIn; }

    public void setStatus(String status) { this.status = status; }
    public void setCheckedIn(boolean checkedIn) { this.checkedIn = checkedIn; }

    public String getSeatsText() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < seats.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(seats.get(i));
        }
        return sb.toString();
    }
}
