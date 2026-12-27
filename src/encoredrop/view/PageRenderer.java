package encoredrop.view;

import encoredrop.model.Booking;
import encoredrop.model.DropHub;
import encoredrop.model.Event;
import encoredrop.model.ShuttleRoute;
import encoredrop.model.TicketTier;
import encoredrop.service.BookingService;
import encoredrop.service.BusAllocatorService;
import encoredrop.service.PricingEngine;

import java.util.List;

/**
 * Pure Java server-side HTML renderer for all EncoreDrop views.
 * Zero JavaScript required — every interaction uses standard HTTP GET/POST.
 */
public final class PageRenderer {

    private PageRenderer() {}

    private static int activeTicketCount(BookingService svc) {
        int count = 0;
        for (Booking b : svc.getBookings()) {
            if ("Confirmed".equals(b.getStatus())) count++;
        }
        return count;
    }

    // ==================== 1. HOME / CONCERTS ====================
    public static String renderHome(BookingService svc, String query, String hubFilter) {
        List<DropHub> hubs = svc.getHubs();
        List<Event> events = svc.getEvents();
        int totalBooked = 0;
        for (Event ev : events) {
            for (ShuttleRoute rt : ev.getRoutes()) totalBooked += rt.getTotalBookedCount();
        }

        String q = query == null ? "" : query.trim().toLowerCase();
        String hf = (hubFilter == null || hubFilter.isEmpty()) ? "all" : hubFilter;

        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"hero\">")
          .append("<div>")
          .append("<div class=\"eyebrow\">Event-Only &bull; Drop-Only Night Shuttles</div>")
          .append("<h1>The show ends.<br><span class=\"grad\">Your ride shouldn't cost 4&times;.</span></h1>")
          .append("<p class=\"hero-sub\">Skip post-concert cab chaos and surge hikes. Reserve a guaranteed seat straight from the venue exit to major hubs like <strong>Marathahalli</strong> and <strong>Mangala</strong>&mdash;then take a quick, safe auto home.</p>")
          .append("<div style=\"display:flex;gap:12px;flex-wrap:wrap;\">")
          .append("<a class=\"btn btn-primary\" href=\"#events\">Book a Shuttle Seat</a>")
          .append("<a class=\"btn btn-outline\" href=\"/calculator\">Compare Cab Surge</a>")
          .append("</div>")
          .append("<div class=\"stats\">")
          .append("<div class=\"stat\"><strong>").append(events.size()).append("</strong><span>Live Concerts</span></div>")
          .append("<div class=\"stat\"><strong>").append(hubs.size()).append("</strong><span>Drop-Off Hubs</span></div>")
          .append("<div class=\"stat\"><strong>").append(HtmlLayout.inr(149)).append("+</strong><span>Flat Fare</span></div>")
          .append("<div class=\"stat\"><strong>").append(totalBooked).append("</strong><span>Riders Booked</span></div>")
          .append("</div></div>")
          .append("<div class=\"card\">")
          .append("<div style=\"display:flex;justify-content:space-between;align-items:center;\"><span class=\"tag tag-emerald\">Sample Savings</span><span class=\"small muted\">10:45 PM Exit</span></div>")
          .append("<div class=\"compare\">")
          .append("<div class=\"cmp bad\"><div><strong>Cab (3.1&times; surge)</strong><div class=\"small muted\">~42 min wait &bull; cancellations</div></div><strong>").append(HtmlLayout.inr(980)).append("</strong></div>")
          .append("<div class=\"cmp good\"><div><strong>EncoreDrop to Marathahalli</strong><div class=\"small muted\">Gate 3 &bull; Guaranteed seat</div></div><strong>").append(HtmlLayout.inr(199)).append("</strong></div>")
          .append("</div>")
          .append("<div style=\"display:flex;justify-content:space-between;align-items:center;border-top:1px solid var(--bd);padding-top:12px;\">")
          .append("<span class=\"small muted\">Auto stand right at every hub</span><span class=\"tag tag-emerald\">Save ").append(HtmlLayout.inr(781)).append("</span></div>")
          .append("</div></section>");

        // Filter bar
        sb.append("<section class=\"section\" id=\"events\">")
          .append("<div class=\"section-head\"><div><h2>Upcoming Concerts &amp; Event Shuttles</h2>")
          .append("<p class=\"muted small\">Bundle your concert ticket or book shuttle-only if you already have passes.</p></div>")
          .append("<form class=\"filter-row\" method=\"GET\" action=\"/\">")
          .append("<input type=\"search\" name=\"q\" value=\"").append(HtmlLayout.esc(query)).append("\" placeholder=\"Search artist, venue, or hub...\">")
          .append("<select name=\"hub\"><option value=\"all\">All hubs</option>");
        for (DropHub h : hubs) {
            sb.append("<option value=\"").append(h.getId()).append("\"").append(h.getId().equals(hf) ? " selected" : "")
              .append(">").append(HtmlLayout.esc(h.getName())).append("</option>");
        }
        sb.append("</select><button class=\"btn btn-outline btn-sm\" type=\"submit\">Filter</button></form></div>");

        // Event cards
        StringBuilder cards = new StringBuilder();
        int shown = 0;
        for (Event ev : events) {
            List<String> evHubs = ev.getUniqueHubIds();
            if (!"all".equals(hf) && !evHubs.contains(hf)) continue;
            String haystack = (ev.getTitle() + " " + ev.getArtist() + " " + ev.getVenue()).toLowerCase();
            boolean hubMatch = false;
            for (String hid : evHubs) {
                DropHub h = svc.findHub(hid);
                if (h != null && h.getName().toLowerCase().contains(q)) hubMatch = true;
            }
            if (!q.isEmpty() && !haystack.contains(q) && !hubMatch) continue;

            shown++;
            int minFare = Integer.MAX_VALUE;
            int openSeats = 0;
            for (String hid : evHubs) {
                DropHub h = svc.findHub(hid);
                if (h != null && h.getBaseFare() < minFare) minFare = h.getBaseFare();
            }
            for (ShuttleRoute rt : ev.getRoutes()) openSeats += BusAllocatorService.getAvailableOnCurrentBus(rt);

            cards.append("<article class=\"event-card\">")
                 .append("<div class=\"event-banner\" style=\"background:").append(ev.getGradient()).append(";\">")
                 .append("<div style=\"display:flex;justify-content:space-between;gap:8px;align-items:center;\">")
                 .append("<span class=\"tag tag-amber\">").append(HtmlLayout.esc(ev.getCategory())).append("</span>")
                 .append("<span class=\"tag tag-danger\">~").append(ev.getExpectedSurge()).append("&times; Surge</span></div>")
                 .append("<h3>").append(HtmlLayout.esc(ev.getTitle())).append("</h3></div>")
                 .append("<div class=\"event-body\">")
                 .append("<div class=\"small muted\"><strong>").append(HtmlLayout.esc(ev.getArtist())).append("</strong><br>")
                 .append(HtmlLayout.esc(ev.getDate())).append(" &bull; Ends ").append(HtmlLayout.esc(ev.getEndTime())).append("<br>")
                 .append(HtmlLayout.esc(ev.getVenue())).append(" &bull; ").append(HtmlLayout.esc(ev.getPickupGate())).append("<br>")
                 .append("<span class=\"em\">").append(openSeats).append(" seats left across ").append(ev.getRoutes().size()).append(" waves</span></div>")
                 .append("<div class=\"chips\">");
            for (int i = 0; i < Math.min(5, evHubs.size()); i++) {
                DropHub h = svc.findHub(evHubs.get(i));
                if (h != null) cards.append("<span class=\"chip\">").append(HtmlLayout.esc(h.getName())).append("</span>");
            }
            cards.append("</div><div class=\"event-foot\">")
                 .append("<div><div class=\"small muted\">Drop shuttle from</div><strong class=\"em\" style=\"font-size:1.18rem;\">")
                 .append(HtmlLayout.inr(minFare)).append("</strong></div>")
                 .append("<a class=\"btn btn-primary btn-sm\" href=\"/book?eventId=").append(HtmlLayout.urlEnc(ev.getId())).append("\">Book Seat</a>")
                 .append("</div></div></article>");
        }

        if (shown == 0) {
            sb.append("<div class=\"card\"><h3>No matching concerts found</h3><p class=\"muted small\" style=\"margin-top:6px;\">Try clearing your filters.</p>"
              + "<a class=\"btn btn-outline btn-sm\" style=\"margin-top:12px;\" href=\"/\">Show All</a></div>");
        } else {
            sb.append("<div class=\"grid-events\">").append(cards).append("</div>");
        }
        sb.append("</section>");

        // Drop-off hubs section
        sb.append("<section class=\"section\"><h2>Safe Neighborhood Drop-Off Hubs</h2>")
          .append("<p class=\"muted small\" style=\"margin:4px 0 18px;\">Express one-way routes to lit transit hubs with active auto stands.</p>")
          .append("<div class=\"hub-grid\">");
        for (DropHub h : hubs) {
            sb.append("<div class=\"card\">")
              .append("<div style=\"display:flex;justify-content:space-between;\"><h4>").append(HtmlLayout.esc(h.getName()))
              .append("</h4><strong style=\"color:var(--am);\">").append(HtmlLayout.inr(h.getBaseFare())).append("</strong></div>")
              .append("<div class=\"small muted\" style=\"margin:4px 0;\">").append(HtmlLayout.esc(h.getZone()))
              .append(" &bull; ").append(h.getDistanceKm()).append(" km &bull; ").append(h.getEstMins()).append(" min</div>")
              .append("<div class=\"small\">").append(HtmlLayout.esc(h.getLandmark())).append("</div>")
              .append("<div class=\"small em\" style=\"margin-top:8px;padding-top:8px;border-top:1px dashed var(--bd);\">")
              .append(HtmlLayout.esc(h.getAutoStand())).append("</div></div>");
        }
        sb.append("</div></section>");

        return HtmlLayout.wrap("Concerts", "concerts", activeTicketCount(svc), sb.toString());
    }

    // ==================== 2. BOOKING FLOW & 40-SEAT BUS MAP ====================
    public static String renderBooking(BookingService svc, String eventId, String hubId, String routeId, String errorMsg) {
        Event ev = svc.findEvent(eventId);
        if (ev == null) {
            return HtmlLayout.wrap("Not Found", "concerts", activeTicketCount(svc),
                "<section class=\"section\"><div class=\"card\"><h2>Concert not found</h2><a class=\"btn btn-primary\" style=\"margin-top:12px;\" href=\"/\">Back to Concerts</a></div></section>");
        }

        List<String> hubIds = ev.getUniqueHubIds();
        String chosenHubId = (hubId != null && hubIds.contains(hubId)) ? hubId : hubIds.get(0);
        DropHub hub = svc.findHub(chosenHubId);
        List<ShuttleRoute> waves = ev.findRoutesForHub(chosenHubId);

        ShuttleRoute chosenRoute = (routeId != null) ? ev.findRoute(routeId) : null;
        if (chosenRoute == null || !chosenRoute.getHubId().equals(chosenHubId)) {
            chosenRoute = waves.get(0);
            for (ShuttleRoute w : waves) {
                if (BusAllocatorService.getAvailableOnCurrentBus(w) > 0) {
                    chosenRoute = w;
                    break;
                }
            }
        }

        int estCab = PricingEngine.estimateSurgeCabTotal(hub, ev.getExpectedSurge(), 1);
        int estSave = Math.max(0, estCab - hub.getBaseFare());

        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"section\">")
          .append("<a class=\"small muted\" href=\"/\">&larr; Back to Concerts</a>")
          .append("<div style=\"margin:10px 0 20px;\">")
          .append("<span class=\"tag tag-amber\">").append(HtmlLayout.esc(ev.getCategory())).append("</span>")
          .append("<h2 style=\"margin-top:8px;\">").append(HtmlLayout.esc(ev.getTitle())).append("</h2>")
          .append("<p class=\"small muted\">").append(HtmlLayout.esc(ev.getDate())).append(" &bull; ")
          .append(HtmlLayout.esc(ev.getVenue())).append(" &bull; Pickup: ").append(HtmlLayout.esc(ev.getPickupGate())).append("</p></div>");

        if (errorMsg != null && !errorMsg.isEmpty()) {
            sb.append("<div class=\"alert\">").append(HtmlLayout.esc(errorMsg)).append("</div>");
        }

        // Hub selector links (pure HTTP GET!)
        sb.append("<div class=\"card\" style=\"margin-bottom:18px;\">")
          .append("<h3>1. Choose Your Drop-Off Hub</h3>")
          .append("<div class=\"wave-list\" style=\"margin-top:12px;\">");
        for (String hid : hubIds) {
            DropHub h = svc.findHub(hid);
            if (h == null) continue;
            boolean active = hid.equals(chosenHubId);
            sb.append("<a class=\"wave-btn").append(active ? " active" : "")
              .append("\" href=\"/book?eventId=").append(HtmlLayout.urlEnc(ev.getId()))
              .append("&hubId=").append(HtmlLayout.urlEnc(hid)).append("\">")
              .append("<strong>").append(HtmlLayout.esc(h.getName())).append("</strong> ")
              .append("<span class=\"em\">").append(HtmlLayout.inr(h.getBaseFare())).append("</span></a>");
        }
        sb.append("</div>")
          .append("<p class=\"small muted\" style=\"margin-top:10px;\"><strong>Drop Landmark:</strong> ")
          .append(HtmlLayout.esc(hub.getLandmark())).append(" &bull; <strong>Auto Stand:</strong> ")
          .append(HtmlLayout.esc(hub.getAutoStand())).append(" &bull; <span class=\"em\">Est. savings ~")
          .append(HtmlLayout.inr(estSave)).append("/seat vs. surge cab</span></p>")
          .append("<h3 style=\"margin-top:20px;\">2. Choose Departure Wave</h3>")
          .append("<div class=\"wave-list\" style=\"margin-top:12px;\">");
        for (ShuttleRoute w : waves) {
            int left = BusAllocatorService.getAvailableOnCurrentBus(w);
            boolean active = w.getId().equals(chosenRoute.getId());
            sb.append("<a class=\"wave-btn").append(active ? " active" : "").append(left == 0 ? " full" : "")
              .append("\" href=\"/book?eventId=").append(HtmlLayout.urlEnc(ev.getId()))
              .append("&hubId=").append(HtmlLayout.urlEnc(chosenHubId))
              .append("&routeId=").append(HtmlLayout.urlEnc(w.getId())).append("\">")
              .append("<strong>").append(HtmlLayout.esc(w.getWaveTime())).append("</strong> ")
              .append("<span class=\"small muted\">").append(HtmlLayout.esc(w.getWaveLabel())).append("</span> ")
              .append("<span class=\"tag ").append(left == 0 ? "tag-danger" : "tag-emerald").append("\">")
              .append(left == 0 ? "Full" : left + " left").append("</span></a>");
        }
        sb.append("</div></div>");

        // Form: Seat selection + Bundle + Passenger details
        sb.append("<form method=\"POST\" action=\"/book\">")
          .append("<input type=\"hidden\" name=\"eventId\" value=\"").append(HtmlLayout.esc(ev.getId())).append("\">")
          .append("<input type=\"hidden\" name=\"routeId\" value=\"").append(HtmlLayout.esc(chosenRoute.getId())).append("\">")
          .append("<div class=\"form-grid\">")
          .append("<div class=\"card\"><h3>3. Pick Bus Seats (Max 6)</h3>")
          .append("<p class=\"small muted\" style=\"margin-top:4px;\">Bus #").append(BusAllocatorService.calculateBusesNeeded(chosenRoute))
          .append(" &bull; ").append(HtmlLayout.esc(hub.getName())).append(" &bull; Departs ").append(HtmlLayout.esc(chosenRoute.getWaveTime())).append("</p>")
          .append("<div class=\"bus-shell\"><div class=\"bus-front\"><span>FRONT &bull; ENTRY</span><span>DRIVER</span></div>")
          .append("<div class=\"seat-map\">");
        for (int row = 0; row < 10; row++) {
            for (int col = 0; col < 4; col++) {
                if (col == 2) sb.append("<div></div>");
                int seatNo = row * 4 + col + 1;
                boolean booked = chosenRoute.getBookedSeats().contains(seatNo);
                sb.append("<label class=\"seat-lbl\"><input type=\"checkbox\" name=\"seat\" value=\"")
                  .append(seatNo).append("\"").append(booked ? " disabled" : "")
                  .append("><span>").append(seatNo).append("</span></label>");
            }
        }
        sb.append("</div></div>")
          .append("<p class=\"small muted\">Amber = selected &bull; Red = already booked</p></div>")
          .append("<div class=\"card\"><h3>4. Ticket Option &amp; Passenger Details</h3>")
          .append("<div class=\"fg\" style=\"margin-top:12px;\"><label>Concert Entry Ticket</label>")
          .append("<label class=\"chk\"><input type=\"radio\" name=\"bundleConcert\" value=\"true\" checked> Include concert ticket (+tier price below)</label>")
          .append("<label class=\"chk\"><input type=\"radio\" name=\"bundleConcert\" value=\"false\"> Shuttle only (I already have a concert ticket)</label></div>")
          .append("<div class=\"fg\"><label for=\"tierId\">Concert Ticket Tier (if bundled)</label><select id=\"tierId\" name=\"tierId\">");
        for (TicketTier t : ev.getTicketTiers()) {
            sb.append("<option value=\"").append(HtmlLayout.esc(t.getId())).append("\">")
              .append(HtmlLayout.esc(t.getName())).append(" (").append(HtmlLayout.inr(t.getPrice())).append(" / person)</option>");
        }
        sb.append("</select></div>")
          .append("<div class=\"fg\"><label for=\"extRef\">Existing Ticket ID (optional, shuttle only)</label>")
          .append("<input id=\"extRef\" type=\"text\" name=\"concertTicketRef\" placeholder=\"e.g. BMS-884192\"></div>")
          .append("<div class=\"fg\"><label for=\"pName\">Full Name *</label><input id=\"pName\" type=\"text\" name=\"passengerName\" required placeholder=\"e.g. Ananya Rao\"></div>")
          .append("<div class=\"fg\"><label for=\"pPhone\">Mobile Number *</label><input id=\"pPhone\" type=\"tel\" name=\"phone\" required placeholder=\"9876543210\"></div>")
          .append("<div class=\"fg\"><label for=\"pEmail\">Email (optional)</label><input id=\"pEmail\" type=\"email\" name=\"email\" placeholder=\"ananya@example.com\"></div>")
          .append("<div class=\"fg\"><label>Payment Method (Demo)</label><select name=\"paymentMethod\">")
          .append("<option value=\"UPI\">UPI / GPay / PhonePe</option><option value=\"Card\">Debit / Credit Card</option><option value=\"Wallet\">Concert Wallet</option></select></div>")
          .append("<button class=\"btn btn-primary\" style=\"width:100%;\" type=\"submit\">Confirm &amp; Issue Boarding Pass</button>")
          .append("</div></div></form></section>");

        return HtmlLayout.wrap("Book Shuttle", "concerts", activeTicketCount(svc), sb.toString());
    }

    // ==================== 3. BOARDING PASS ====================
    public static String renderPass(BookingService svc, Booking b, boolean justBooked) {
        if (b == null) {
            return HtmlLayout.wrap("Pass Not Found", "tickets", activeTicketCount(svc),
                "<section class=\"section\"><div class=\"card\"><h2>Booking pass not found</h2><a class=\"btn btn-primary\" style=\"margin-top:12px;\" href=\"/tickets\">View My Tickets</a></div></section>");
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"section\" style=\"max-width:720px;margin:0 auto;\">");
        if (justBooked) {
            sb.append("<div class=\"alert ok\">Booking <strong>").append(HtmlLayout.esc(b.getBookingId()))
              .append("</strong> confirmed by the Java server! Seats <strong>").append(HtmlLayout.esc(b.getSeatsText()))
              .append("</strong> are locked.</div>");
        }
        sb.append(buildPassCard(b, true));
        sb.append("<div class=\"no-print\" style=\"display:flex;gap:10px;flex-wrap:wrap;\">")
          .append("<a class=\"btn btn-outline\" href=\"/tickets\">All My Tickets</a>")
          .append("<a class=\"btn btn-primary\" href=\"/\">Browse More Concerts</a></div></section>");

        return HtmlLayout.wrap("Boarding Pass " + b.getBookingId(), "tickets", activeTicketCount(svc), sb.toString());
    }

    private static String buildPassCard(Booking b, boolean showCancel) {
        boolean cancelled = "Cancelled".equals(b.getStatus());
        String tone = cancelled ? "tag-danger" : (b.isCheckedIn() ? "tag-emerald" : "tag-amber");
        String statusText = cancelled ? "Cancelled" : (b.isCheckedIn() ? "Boarded" : "Confirmed");

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"pass-card\">")
          .append("<div class=\"pass-top\"><div>")
          .append("<div style=\"font-family:monospace;color:var(--am);font-weight:700;letter-spacing:.08em;\">").append(HtmlLayout.esc(b.getBookingId())).append("</div>")
          .append("<h3 style=\"margin-top:4px;\">").append(HtmlLayout.esc(b.getEventTitle())).append("</h3>")
          .append("<div class=\"small muted\">").append(HtmlLayout.esc(b.getEventDate())).append(" &bull; ").append(HtmlLayout.esc(b.getVenue())).append("</div>")
          .append("</div><span class=\"tag ").append(tone).append("\">").append(statusText).append("</span></div>")
          .append("<div class=\"pass-body\"><div class=\"pass-grid\">")
          .append("<div><span>Passenger</span><strong>").append(HtmlLayout.esc(b.getPassengerName())).append("</strong></div>")
          .append("<div><span>Drop-Off Hub</span><strong>").append(HtmlLayout.esc(b.getHubName())).append("</strong></div>")
          .append("<div><span>Departure Wave</span><strong>").append(HtmlLayout.esc(b.getWaveTime())).append("</strong></div>")
          .append("<div><span>Seat(s)</span><strong>").append(HtmlLayout.esc(b.getSeatsText())).append("</strong></div>")
          .append("<div><span>Pickup Gate</span><strong>").append(HtmlLayout.esc(b.getPickupGate())).append("</strong></div>")
          .append("<div><span>Total Paid</span><strong>").append(HtmlLayout.inr(b.getGrandTotal()))
          .append(b.isBundleConcert() ? " (incl. show)" : " (shuttle)").append("</strong></div>")
          .append("</div><div class=\"qr\">").append(HtmlLayout.qrSvg(b.getBookingId())).append("</div></div>")
          .append("<div class=\"pass-tip\"><strong>Drop Landmark:</strong> ").append(HtmlLayout.esc(b.getLandmark()))
          .append("<br><strong>Last-Mile Auto:</strong> ").append(HtmlLayout.esc(b.getAutoStand())).append("</div>")
          .append("<div class=\"pass-foot no-print\">")
          .append("<span class=\"small em\">").append(cancelled ? "Seats returned to route" : "Est. saved " + HtmlLayout.inr(b.getEstimatedSavings()) + " vs. surge cab").append("</span>")
          .append("<div style=\"display:flex;gap:8px;\">")
          .append("<a class=\"btn btn-outline btn-sm\" href=\"/pass?id=").append(HtmlLayout.urlEnc(b.getBookingId())).append("\">Open Pass</a>");
        if (showCancel && !cancelled) {
            sb.append("<form method=\"POST\" action=\"/cancel\" style=\"margin:0;\">")
              .append("<input type=\"hidden\" name=\"bookingId\" value=\"").append(HtmlLayout.esc(b.getBookingId())).append("\">")
              .append("<button class=\"btn btn-danger btn-sm\" type=\"submit\">Cancel</button></form>");
        }
        sb.append("</div></div></div>");
        return sb.toString();
    }

    // ==================== 4. MY TICKETS ====================
    public static String renderTickets(BookingService svc, String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"section\"><div class=\"section-head\"><div><h2>My Boarding Passes</h2>")
          .append("<p class=\"small muted\">Show your code at the exit gate to board your express drop shuttle.</p></div>")
          .append("<form class=\"filter-row\" method=\"GET\" action=\"/tickets\">")
          .append("<input type=\"search\" name=\"q\" value=\"").append(HtmlLayout.esc(query)).append("\" placeholder=\"Search ID, name, or hub...\">")
          .append("<button class=\"btn btn-outline btn-sm\" type=\"submit\">Search</button></form></div>");

        int shown = 0;
        for (Booking b : svc.getBookings()) {
            String hay = (b.getBookingId() + " " + b.getPassengerName() + " " + b.getHubName() + " " + b.getEventTitle()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            shown++;
            sb.append(buildPassCard(b, true));
        }
        if (shown == 0) {
            sb.append("<div class=\"card\"><h3>No boarding passes found</h3><p class=\"muted small\" style=\"margin:6px 0 12px;\">Book your first concert shuttle seat to see it here.</p>"
              + "<a class=\"btn btn-primary btn-sm\" href=\"/\">Browse Concerts</a></div>");
        }
        sb.append("</section>");
        return HtmlLayout.wrap("My Tickets", "tickets", activeTicketCount(svc), sb.toString());
    }

    // ==================== 5. FARE CALCULATOR ====================
    public static String renderCalculator(BookingService svc, String hubId, double surge, int riders, int autoFare) {
        List<DropHub> hubs = svc.getHubs();
        DropHub hub = svc.findHub(hubId);
        if (hub == null) hub = hubs.get(0);

        int cabTotal = PricingEngine.estimateSurgeCabTotal(hub, surge, riders);
        int shuttleTotal = PricingEngine.estimateShuttleWithAuto(hub, riders, autoFare);
        int savings = cabTotal - shuttleTotal;
        int max = Math.max(1, Math.max(cabTotal, shuttleTotal));
        int cabPct = Math.round((cabTotal * 100f) / max);
        int shutPct = Math.round((shuttleTotal * 100f) / max);
        int cabsNeeded = (int) Math.ceil(riders / 4.0);

        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"section\"><div class=\"section-head\"><div><h2>Cab Surge vs. EncoreDrop Calculator</h2>")
          .append("<p class=\"small muted\">Calculated live on the Java server via <code>PricingEngine</code>.</p></div></div>")
          .append("<div class=\"form-grid\">")
          .append("<form class=\"card\" method=\"GET\" action=\"/calculator\">")
          .append("<div class=\"fg\"><label for=\"hub\">Drop-Off Hub</label><select id=\"hub\" name=\"hub\">");
        for (DropHub h : hubs) {
            sb.append("<option value=\"").append(h.getId()).append("\"").append(h.getId().equals(hub.getId()) ? " selected" : "")
              .append(">").append(HtmlLayout.esc(h.getName())).append(" (").append(HtmlLayout.inr(h.getBaseFare())).append(")</option>");
        }
        sb.append("</select></div>")
          .append("<div class=\"fg\"><label for=\"surge\">Expected Cab Surge Multiplier (&times;)</label>")
          .append("<input id=\"surge\" type=\"number\" name=\"surge\" step=\"0.1\" min=\"1.2\" max=\"5.0\" value=\"").append(surge).append("\"></div>")
          .append("<div class=\"fg\"><label for=\"riders\">Number of Friends (1&ndash;6)</label>")
          .append("<input id=\"riders\" type=\"number\" name=\"riders\" min=\"1\" max=\"6\" value=\"").append(riders).append("\"></div>")
          .append("<div class=\"fg\"><label for=\"auto\">Last-Mile Auto Fare (Hub &rarr; Home)</label><select id=\"auto\" name=\"auto\">")
          .append("<option value=\"0\"").append(autoFare == 0 ? " selected" : "").append(">Walking (").append(HtmlLayout.inr(0)).append(")</option>")
          .append("<option value=\"45\"").append(autoFare == 45 ? " selected" : "").append(">Short auto ~1.5 km (").append(HtmlLayout.inr(45)).append(")</option>")
          .append("<option value=\"80\"").append(autoFare == 80 ? " selected" : "").append(">Medium auto ~3 km (").append(HtmlLayout.inr(80)).append(")</option>")
          .append("<option value=\"120\"").append(autoFare == 120 ? " selected" : "").append(">Longer auto ~5 km (").append(HtmlLayout.inr(120)).append(")</option>")
          .append("</select></div>")
          .append("<button class=\"btn btn-primary\" style=\"width:100%;\" type=\"submit\">Recalculate</button></form>")
          .append("<div class=\"card\">")
          .append("<div class=\"alert").append(savings >= 0 ? " ok" : "").append("\">")
          .append(savings >= 0
              ? "<strong>EncoreDrop saves " + HtmlLayout.inr(savings) + " total</strong> (" + Math.round((savings * 100f) / cabTotal) + "% cheaper)"
              : "<strong>Splitting a low-surge cab is cheaper</strong>, though post-concert waits still spike.")
          .append("</div>")
          .append("<div style=\"margin-bottom:14px;\"><div style=\"display:flex;justify-content:space-between;\"><span>Cab (").append(cabsNeeded).append(" &times; ").append(surge).append("&times; surge)</span><strong>").append(HtmlLayout.inr(cabTotal)).append("</strong></div>")
          .append("<div class=\"bar-track\"><div class=\"bar-fill\" style=\"width:").append(cabPct).append("%;background:var(--dg);\"></div></div></div>")
          .append("<div style=\"margin-bottom:18px;\"><div style=\"display:flex;justify-content:space-between;\"><span>EncoreDrop Shuttle + Auto</span><strong>").append(HtmlLayout.inr(shuttleTotal)).append("</strong></div>")
          .append("<div class=\"bar-track\"><div class=\"bar-fill\" style=\"width:").append(shutPct).append("%;background:var(--em);\"></div></div></div>")
          .append("<div class=\"kpis\" style=\"grid-template-columns:1fr 1fr;margin-bottom:14px;\">")
          .append("<div class=\"kpi\"><span class=\"small muted\">Per Person (Cab)</span><strong>").append(HtmlLayout.inr(Math.round(cabTotal / (float) riders))).append("</strong></div>")
          .append("<div class=\"kpi\"><span class=\"small muted\">Per Person (Shuttle)</span><strong class=\"em\">").append(HtmlLayout.inr(Math.round(shuttleTotal / (float) riders))).append("</strong></div></div>")
          .append("<a class=\"btn btn-primary\" style=\"width:100%;\" href=\"/\">Book a Shuttle Seat</a>")
          .append("</div></div></section>");

        return HtmlLayout.wrap("Fare Compare", "calculator", activeTicketCount(svc), sb.toString());
    }

    // ==================== 6. ADMIN HUB ====================
    public static String renderAdmin(BookingService svc, String notice, String error) {
        List<Event> events = svc.getEvents();
        List<Booking> bookings = svc.getBookings();
        int totalPass = 0, totalBuses = 0, totalRoutes = 0, totalSavings = 0;

        StringBuilder routeRows = new StringBuilder();
        for (Event ev : events) {
            for (ShuttleRoute rt : ev.getRoutes()) {
                totalRoutes++;
                DropHub h = svc.findHub(rt.getHubId());
                int booked = rt.getTotalBookedCount();
                int buses = BusAllocatorService.calculateBusesNeeded(rt);
                int cap = BusAllocatorService.getTotalCapacity(rt);
                int pct = BusAllocatorService.getUtilizationPct(rt);
                totalPass += booked;
                totalBuses += buses;
                if (h != null) totalSavings += PricingEngine.estimateSavingsForBooking(h, ev.getExpectedSurge(), booked);

                routeRows.append("<tr><td><strong>").append(HtmlLayout.esc(ev.getTitle())).append("</strong><div class=\"small muted\">").append(HtmlLayout.esc(ev.getDate())).append("</div></td>")
                    .append("<td>").append(HtmlLayout.esc(h != null ? h.getName() : rt.getHubId())).append("</td>")
                    .append("<td>").append(HtmlLayout.esc(rt.getWaveTime())).append("<div class=\"small muted\">").append(HtmlLayout.esc(rt.getWaveLabel())).append("</div></td>")
                    .append("<td><strong>").append(booked).append("</strong> / ").append(cap).append("</td>")
                    .append("<td>").append(pct).append("%</td>")
                    .append("<td><strong>").append(buses).append("</strong></td>")
                    .append("<td><span class=\"tag tag-").append(BusAllocatorService.getStatusTone(rt)).append("\">")
                    .append(HtmlLayout.esc(BusAllocatorService.getStatusLabel(rt))).append("</span></td></tr>");
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<section class=\"section\"><div class=\"section-head\"><div><h2>Organizer &amp; Auto-Bus Allocator</h2>")
          .append("<p class=\"small muted\">Powered by <code>BusAllocatorService</code> (40 seats per bus).</p></div>")
          .append("<form method=\"POST\" action=\"/admin/reset\"><button class=\"btn btn-outline btn-sm\" type=\"submit\">Reset Demo Data</button></form></div>");

        if (notice != null && !notice.isEmpty()) sb.append("<div class=\"alert ok\">").append(HtmlLayout.esc(notice)).append("</div>");
        if (error != null && !error.isEmpty()) sb.append("<div class=\"alert\">").append(HtmlLayout.esc(error)).append("</div>");

        sb.append("<div class=\"kpis\">")
          .append("<div class=\"kpi\"><span class=\"small muted\">Total Passengers</span><strong>").append(totalPass).append("</strong><span class=\"small muted\">").append(totalRoutes).append(" routes</span></div>")
          .append("<div class=\"kpi\"><span class=\"small muted\">Buses Auto-Allocated</span><strong>").append(totalBuses).append("</strong><span class=\"small muted\">40-seat coaches</span></div>")
          .append("<div class=\"kpi\"><span class=\"small muted\">Active User Bookings</span><strong>").append(activeTicketCount(svc)).append("</strong></div>")
          .append("<div class=\"kpi\"><span class=\"small muted\">Est. Crowd Savings</span><strong class=\"em\">").append(HtmlLayout.inr(totalSavings)).append("</strong></div></div>");

        sb.append("<div class=\"card\" style=\"margin-bottom:20px;\"><h3 style=\"margin-bottom:12px;\">Route Demand &amp; Fleet Allocation</h3>")
          .append("<div class=\"table-wrap\"><table><thead><tr><th>Event</th><th>Hub</th><th>Wave</th><th>Booked</th><th>Util.</th><th>Buses</th><th>Status</th></tr></thead><tbody>")
          .append(routeRows).append("</tbody></table></div></div>");

        // Manifest
        sb.append("<div class=\"card\" style=\"margin-bottom:20px;\"><h3 style=\"margin-bottom:12px;\">Passenger Check-In Manifest</h3>")
          .append("<div class=\"table-wrap\"><table><thead><tr><th>ID</th><th>Passenger</th><th>Event / Wave</th><th>Hub</th><th>Seats</th><th>Fare</th><th>Check-In</th></tr></thead><tbody>");
        for (Booking b : bookings) {
            sb.append("<tr><td><code>").append(HtmlLayout.esc(b.getBookingId())).append("</code></td>")
              .append("<td><strong>").append(HtmlLayout.esc(b.getPassengerName())).append("</strong><div class=\"small muted\">").append(HtmlLayout.esc(b.getPhone())).append("</div></td>")
              .append("<td>").append(HtmlLayout.esc(b.getEventTitle())).append("<div class=\"small muted\">").append(HtmlLayout.esc(b.getWaveTime())).append("</div></td>")
              .append("<td>").append(HtmlLayout.esc(b.getHubName())).append("</td>")
              .append("<td>").append(HtmlLayout.esc(b.getSeatsText())).append("</td>")
              .append("<td>").append(HtmlLayout.inr(b.getGrandTotal())).append("</td><td>");
            if ("Cancelled".equals(b.getStatus())) {
                sb.append("<span class=\"tag tag-danger\">Cancelled</span>");
            } else {
                sb.append("<form method=\"POST\" action=\"/checkin\" style=\"margin:0;\">")
                  .append("<input type=\"hidden\" name=\"bookingId\" value=\"").append(HtmlLayout.esc(b.getBookingId())).append("\">")
                  .append("<button class=\"btn btn-sm ").append(b.isCheckedIn() ? "btn-em" : "btn-outline").append("\" type=\"submit\">")
                  .append(b.isCheckedIn() ? "Boarded" : "Mark Boarded").append("</button></form>");
            }
            sb.append("</td></tr>");
        }
        sb.append("</tbody></table></div></div>");

        // Add Event form
        sb.append("<div class=\"card\"><h3 style=\"margin-bottom:12px;\">Add New Concert &amp; Shuttle Routes</h3>")
          .append("<form method=\"POST\" action=\"/admin/events\">")
          .append("<div class=\"form-grid\">")
          .append("<div class=\"fg\"><label>Concert Name *</label><input name=\"title\" required placeholder=\"e.g. Arijit Singh Live\"></div>")
          .append("<div class=\"fg\"><label>Venue *</label><input name=\"venue\" required placeholder=\"e.g. NICE Grounds\"></div>")
          .append("<div class=\"fg\"><label>Pickup Gate *</label><input name=\"pickupGate\" required placeholder=\"e.g. Gate 2 Bus Bay\"></div>")
          .append("<div class=\"fg\"><label>Date *</label><input type=\"date\" name=\"date\" required></div>")
          .append("<div class=\"fg\"><label>End Time *</label><input type=\"time\" name=\"endTime\" value=\"22:00\" required></div>")
          .append("<div class=\"fg\"><label>Category</label><select name=\"category\"><option>Concert</option><option>Festival</option><option>Comedy</option><option>Sports</option></select></div>")
          .append("<div class=\"fg\"><label>Expected Cab Surge (&times;)</label><input type=\"number\" name=\"expectedSurge\" step=\"0.1\" min=\"1.2\" max=\"5\" value=\"3.0\"></div>")
          .append("</div><div class=\"fg\"><label>Select Drop-Off Hubs *</label><div class=\"checks\">");
        int i = 0;
        for (DropHub h : svc.getHubs()) {
            sb.append("<label class=\"chk\"><input type=\"checkbox\" name=\"hubId\" value=\"").append(h.getId())
              .append("\"").append(i < 4 ? " checked" : "").append(">").append(HtmlLayout.esc(h.getName())).append("</label>");
            i++;
        }
        sb.append("</div></div><button class=\"btn btn-primary\" type=\"submit\">Create Event &amp; Auto-Generate Waves</button></form></div></section>");

        return HtmlLayout.wrap("Admin Hub", "admin", activeTicketCount(svc), sb.toString());
    }
}
