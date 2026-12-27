package encoredrop.service;

import encoredrop.model.Booking;
import encoredrop.model.DropHub;
import encoredrop.model.Event;
import encoredrop.model.ShuttleRoute;
import encoredrop.model.TicketTier;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Default seed dataset: 8 drop-off hubs (including Marathahalli and Mangala),
 * 4 upcoming concerts/events, and 1 sample booking.
 */
public final class SeedData {

    private SeedData() {}

    public static List<DropHub> createHubs() {
        return Arrays.asList(
            new DropHub("marathahalli", "Marathahalli", "East",
                "Marathahalli Bridge Bus Bay (Near Kalamandir)", 18, 199, 330,
                "24/7 Prepaid & Meter Auto Stand right outside the bay", 42),
            new DropHub("mangala", "Mangala", "South-East",
                "Mangala Main Junction / Opp. Metro Feeder Point", 14, 169, 280,
                "Well-lit auto stand 50 m north of drop point", 32),
            new DropHub("koramangala", "Koramangala", "South",
                "Sony World Signal Bus Stop, 80ft Road", 13, 159, 265,
                "Active night auto queue next to 80ft Road plaza", 30),
            new DropHub("indiranagar", "Indiranagar", "Central-East",
                "100ft Road Metro Station Exit B", 11, 149, 240,
                "Dedicated auto lane beneath Metro Exit B", 26),
            new DropHub("hsr", "HSR Layout", "South",
                "BDA Complex Main Entrance, Sector 6", 16, 189, 310,
                "Night auto bay beside BDA Complex gate", 38),
            new DropHub("whitefield", "Whitefield", "East",
                "ITPL Main Gate / Hopefarm Circle", 23, 229, 410,
                "Security-patrolled auto stand at Hopefarm Circle", 52),
            new DropHub("hebbal", "Hebbal", "North",
                "Hebbal Flyover Service Bay (Opp. Esteem Mall)", 15, 179, 295,
                "Highway-safe auto stand near Esteem Mall entrance", 35),
            new DropHub("ecity", "Electronic City", "South",
                "Infosys Gate 1 / Elevated Toll Exit", 24, 239, 430,
                "24/7 auto & shared-ride bay at Phase 1 Gate", 48)
        );
    }

    private static List<Integer> waveSeats(int count, int seed) {
        List<Integer> booked = new ArrayList<>();
        int cap = BusAllocatorService.BUS_CAPACITY;
        for (int i = 1; i <= cap && booked.size() < count; i++) {
            int val = (i * 7 + seed * 13) % cap;
            int seatNo = val == 0 ? cap : val;
            if (!booked.contains(seatNo)) booked.add(seatNo);
        }
        Collections.sort(booked);
        return booked;
    }

    private static List<Integer> fullBus() {
        List<Integer> seats = new ArrayList<>();
        for (int i = 1; i <= BusAllocatorService.BUS_CAPACITY; i++) seats.add(i);
        return seats;
    }

    private static String futureDate(int daysAhead) {
        return LocalDate.now().plusDays(daysAhead).toString();
    }

    public static List<Event> createEvents() {
        List<Event> events = new ArrayList<>();

        events.add(new Event(
            "ev-neon-nights", "Midnight Echoes: Live Arena Tour",
            "The Velvet Static + Guest DJs", "Concert",
            "Bhartiya Arena Grounds", "Gate 3 - Dedicated Shuttle Bay",
            futureDate(4), "22:30", 3.1,
            "linear-gradient(135deg, #431407 0%, #9a3412 52%, #f59e0b 100%)",
            Arrays.asList(
                new TicketTier("ga", "General Standing", 1199),
                new TicketTier("fan", "Fan Pit", 2499),
                new TicketTier("vip", "VIP Deck", 4299)
            ),
            Arrays.asList(
                new ShuttleRoute("rt-nn-mar-1", "marathahalli", "22:45", "Wave 1 (+15 min)", waveSeats(34, 1), 0),
                new ShuttleRoute("rt-nn-mar-2", "marathahalli", "23:05", "Wave 2 (+35 min)", waveSeats(18, 2), 0),
                new ShuttleRoute("rt-nn-man-1", "mangala", "22:45", "Wave 1 (+15 min)", waveSeats(27, 3), 0),
                new ShuttleRoute("rt-nn-man-2", "mangala", "23:05", "Wave 2 (+35 min)", waveSeats(14, 4), 0),
                new ShuttleRoute("rt-nn-kor-1", "koramangala", "22:50", "Wave 1 (+20 min)", waveSeats(38, 5), 0),
                new ShuttleRoute("rt-nn-ind-1", "indiranagar", "22:50", "Wave 1 (+20 min)", waveSeats(22, 6), 0),
                new ShuttleRoute("rt-nn-wfd-1", "whitefield", "23:00", "Wave 1 (+30 min)", waveSeats(7, 7), 0)
            )
        ));

        events.add(new Event(
            "ev-pulse-bass", "Pulse & Bass Open-Air Festival",
            "Lineup of 6 Electronic Acts", "Festival",
            "NICE Exhibition Grounds", "Gate 1 - Express Exit Lane",
            futureDate(9), "22:00", 3.4,
            "linear-gradient(135deg, #064e3b 0%, #047857 52%, #10b981 100%)",
            Arrays.asList(
                new TicketTier("ga", "Festival Pass", 1499),
                new TicketTier("gold", "Front Stage Pass", 2999),
                new TicketTier("lounge", "Sky Lounge", 4999)
            ),
            Arrays.asList(
                new ShuttleRoute("rt-pb-mar-1", "marathahalli", "22:15", "Wave 1 (+15 min)", waveSeats(29, 8), 0),
                new ShuttleRoute("rt-pb-man-1", "mangala", "22:20", "Wave 1 (+20 min)", waveSeats(21, 9), 0),
                new ShuttleRoute("rt-pb-hsr-1", "hsr", "22:20", "Wave 1 (+20 min)", waveSeats(31, 10), 0),
                new ShuttleRoute("rt-pb-heb-1", "hebbal", "22:30", "Wave 1 (+30 min)", waveSeats(16, 11), 0),
                new ShuttleRoute("rt-pb-ec-1", "ecity", "22:35", "Wave 1 (+35 min)", fullBus(), 6)
            )
        ));

        events.add(new Event(
            "ev-laugh-riot", "Late-Night Standup Gala",
            "Rohan Desai & Friends", "Comedy",
            "Orion Amphitheatre", "South Plaza Bus Pickup",
            futureDate(12), "21:45", 2.3,
            "linear-gradient(135deg, #1e1b4b 0%, #4338ca 55%, #818cf8 100%)",
            Arrays.asList(
                new TicketTier("silver", "Silver Seating", 699),
                new TicketTier("gold", "Gold Center", 1199),
                new TicketTier("front", "Front Row", 1899)
            ),
            Arrays.asList(
                new ShuttleRoute("rt-lr-man-1", "mangala", "22:00", "Wave 1 (+15 min)", waveSeats(19, 13), 0),
                new ShuttleRoute("rt-lr-kor-1", "koramangala", "22:00", "Wave 1 (+15 min)", waveSeats(25, 14), 0),
                new ShuttleRoute("rt-lr-ind-1", "indiranagar", "22:05", "Wave 1 (+20 min)", waveSeats(15, 15), 0),
                new ShuttleRoute("rt-lr-mar-1", "marathahalli", "22:15", "Wave 1 (+30 min)", waveSeats(8, 16), 0)
            )
        ));

        events.add(new Event(
            "ev-derby-night", "Floodlight T20 Showdown",
            "City Strikers vs. Coastal Titans", "Sports",
            "Central Stadium Bowl", "Gate 7 - North Parking Bay",
            futureDate(16), "23:15", 2.9,
            "linear-gradient(135deg, #4c0519 0%, #be123c 55%, #f97316 100%)",
            Arrays.asList(
                new TicketTier("stand", "East Stand", 899),
                new TicketTier("club", "Club Terrace", 1999),
                new TicketTier("box", "Hospitality Box", 3799)
            ),
            Arrays.asList(
                new ShuttleRoute("rt-dn-mar-1", "marathahalli", "23:30", "Wave 1 (+15 min)", waveSeats(36, 17), 0),
                new ShuttleRoute("rt-dn-man-1", "mangala", "23:30", "Wave 1 (+15 min)", waveSeats(24, 18), 0),
                new ShuttleRoute("rt-dn-hsr-1", "hsr", "23:40", "Wave 1 (+25 min)", waveSeats(12, 19), 0),
                new ShuttleRoute("rt-dn-wfd-1", "whitefield", "23:45", "Wave 1 (+30 min)", waveSeats(20, 20), 0),
                new ShuttleRoute("rt-dn-heb-1", "hebbal", "23:35", "Wave 1 (+20 min)", waveSeats(17, 21), 0)
            )
        ));

        return events;
    }

    public static List<Booking> createBookings(List<Event> events) {
        List<Booking> bookings = new ArrayList<>();
        if (!events.isEmpty()) {
            Event first = events.get(0);
            bookings.add(new Booking(
                "ED-4821", first.getId(), first.getTitle(), first.getVenue(),
                first.getPickupGate(), first.getDate(), "rt-nn-mar-1", "marathahalli",
                "Marathahalli", "Marathahalli Bridge Bus Bay (Near Kalamandir)",
                "24/7 Prepaid & Meter Auto Stand right outside the bay",
                "22:45", "Wave 1 (+15 min)", Arrays.asList(12, 13),
                true, "General Standing", null, 2398, 199, 398, 2796, 625,
                "Karthik Nair", "9845012345", "karthik@example.com", "UPI",
                "Confirmed", false
            ));
        }
        return bookings;
    }
}
