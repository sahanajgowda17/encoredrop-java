/* ==========================================================================
   EncoreDrop — Seed Data (Drop-Off Hubs, Upcoming Concerts & Sample Bookings)
   ========================================================================== */

const BUS_CAPACITY = 40;
const LOW_DEMAND_THRESHOLD = 10;

const DROP_HUBS = [
  {
    id: "marathahalli",
    name: "Marathahalli",
    zone: "East",
    landmark: "Marathahalli Bridge Bus Bay (Near Kalamandir)",
    distanceKm: 18,
    baseFare: 199,
    baseCabFare: 330,
    autoStand: "24/7 Prepaid & Meter Auto Stand right outside the bay",
    estMins: 42
  },
  {
    id: "mangala",
    name: "Mangala",
    zone: "South-East",
    landmark: "Mangala Main Junction / Opp. Metro Feeder Point",
    distanceKm: 14,
    baseFare: 169,
    baseCabFare: 280,
    autoStand: "Well-lit auto stand 50 m north of drop point",
    estMins: 32
  },
  {
    id: "koramangala",
    name: "Koramangala",
    zone: "South",
    landmark: "Sony World Signal Bus Stop, 80ft Road",
    distanceKm: 13,
    baseFare: 159,
    baseCabFare: 265,
    autoStand: "Active night auto queue next to 80ft Road plaza",
    estMins: 30
  },
  {
    id: "indiranagar",
    name: "Indiranagar",
    zone: "Central-East",
    landmark: "100ft Road Metro Station Exit B",
    distanceKm: 11,
    baseFare: 149,
    baseCabFare: 240,
    autoStand: "Dedicated auto lane beneath Metro Exit B",
    estMins: 26
  },
  {
    id: "hsr",
    name: "HSR Layout",
    zone: "South",
    landmark: "BDA Complex Main Entrance, Sector 6",
    distanceKm: 16,
    baseFare: 189,
    baseCabFare: 310,
    autoStand: "Night auto bay beside BDA Complex gate",
    estMins: 38
  },
  {
    id: "whitefield",
    name: "Whitefield",
    zone: "East",
    landmark: "ITPL Main Gate / Hopefarm Circle",
    distanceKm: 23,
    baseFare: 229,
    baseCabFare: 410,
    autoStand: "Security-patrolled auto stand at Hopefarm Circle",
    estMins: 52
  },
  {
    id: "hebbal",
    name: "Hebbal",
    zone: "North",
    landmark: "Hebbal Flyover Service Bay (Opp. Esteem Mall)",
    distanceKm: 15,
    baseFare: 179,
    baseCabFare: 295,
    autoStand: "Highway-safe auto stand near Esteem Mall entrance",
    estMins: 35
  },
  {
    id: "ecity",
    name: "Electronic City",
    zone: "South",
    landmark: "Infosys Gate 1 / Elevated Toll Exit",
    distanceKm: 24,
    baseFare: 239,
    baseCabFare: 430,
    autoStand: "24/7 auto & shared-ride bay at Phase 1 Gate",
    estMins: 48
  }
];

function createWaveSeats(count, seed) {
  const booked = [];
  for (let i = 1; i <= BUS_CAPACITY && booked.length < count; i++) {
    const val = (i * 7 + seed * 13) % BUS_CAPACITY;
    const seatNo = val === 0 ? BUS_CAPACITY : val;
    if (!booked.includes(seatNo)) {
      booked.push(seatNo);
    }
  }
  return booked.sort((a, b) => a - b);
}

function getFutureDate(daysAhead) {
  const d = new Date();
  d.setDate(d.getDate() + daysAhead);
  return d.toISOString().slice(0, 10);
}

function buildSeedState() {
  const events = [
    {
      id: "ev-neon-nights",
      title: "Midnight Echoes: Live Arena Tour",
      artist: "The Velvet Static + Guest DJs",
      category: "Concert",
      venue: "Bhartiya Arena Grounds",
      pickupGate: "Gate 3 — Dedicated Shuttle Bay",
      date: getFutureDate(4),
      endTime: "22:30",
      expectedSurge: 3.1,
      gradient: "linear-gradient(135deg, #431407 0%, #9a3412 50%, #f59e0b 100%)",
      ticketTiers: [
        { id: "ga", name: "General Standing", price: 1199 },
        { id: "fan", name: "Fan Pit", price: 2499 },
        { id: "vip", name: "VIP Deck", price: 4299 }
      ],
      routes: [
        { id: "rt-nn-mar-1", hubId: "marathahalli", waveTime: "22:45", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(34, 1) },
        { id: "rt-nn-mar-2", hubId: "marathahalli", waveTime: "23:05", waveLabel: "Wave 2 (+35 min)", bookedSeats: createWaveSeats(18, 2) },
        { id: "rt-nn-man-1", hubId: "mangala", waveTime: "22:45", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(27, 3) },
        { id: "rt-nn-man-2", hubId: "mangala", waveTime: "23:05", waveLabel: "Wave 2 (+35 min)", bookedSeats: createWaveSeats(14, 4) },
        { id: "rt-nn-kor-1", hubId: "koramangala", waveTime: "22:50", waveLabel: "Wave 1 (+20 min)", bookedSeats: createWaveSeats(38, 5) },
        { id: "rt-nn-ind-1", hubId: "indiranagar", waveTime: "22:50", waveLabel: "Wave 1 (+20 min)", bookedSeats: createWaveSeats(22, 6) },
        { id: "rt-nn-wfd-1", hubId: "whitefield", waveTime: "23:00", waveLabel: "Wave 1 (+30 min)", bookedSeats: createWaveSeats(7, 7) }
      ]
    },
    {
      id: "ev-sunburn-pulse",
      title: "Pulse & Bass Open-Air Festival",
      artist: "Lineup of 6 Electronic Acts",
      category: "Festival",
      venue: "NICE Exhibition Grounds",
      pickupGate: "Gate 1 — Express Exit Lane",
      date: getFutureDate(9),
      endTime: "22:00",
      expectedSurge: 3.4,
      gradient: "linear-gradient(135deg, #064e3b 0%, #047857 52%, #10b981 100%)",
      ticketTiers: [
        { id: "ga", name: "Festival Pass", price: 1499 },
        { id: "gold", name: "Front Stage Pass", price: 2999 },
        { id: "lounge", name: "Sky Lounge", price: 4999 }
      ],
      routes: [
        { id: "rt-pb-mar-1", hubId: "marathahalli", waveTime: "22:15", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(29, 8) },
        { id: "rt-pb-man-1", hubId: "mangala", waveTime: "22:20", waveLabel: "Wave 1 (+20 min)", bookedSeats: createWaveSeats(21, 9) },
        { id: "rt-pb-hsr-1", hubId: "hsr", waveTime: "22:20", waveLabel: "Wave 1 (+20 min)", bookedSeats: createWaveSeats(31, 10) },
        { id: "rt-pb-heb-1", hubId: "hebbal", waveTime: "22:30", waveLabel: "Wave 1 (+30 min)", bookedSeats: createWaveSeats(16, 11) },
        { id: "rt-pb-ec-1", hubId: "ecity", waveTime: "22:35", waveLabel: "Wave 1 (+35 min)", bookedSeats: createWaveSeats(42, 12) }
      ]
    },
    {
      id: "ev-laugh-riot",
      title: "Late-Night Standup Gala",
      artist: "Rohan Desai & Friends",
      category: "Comedy",
      venue: "Orion Amphitheatre",
      pickupGate: "South Plaza Bus Pickup",
      date: getFutureDate(12),
      endTime: "21:45",
      expectedSurge: 2.3,
      gradient: "linear-gradient(135deg, #1e1b4b 0%, #4338ca 55%, #818cf8 100%)",
      ticketTiers: [
        { id: "silver", name: "Silver Seating", price: 699 },
        { id: "gold", name: "Gold Center", price: 1199 },
        { id: "front", name: "Front Row", price: 1899 }
      ],
      routes: [
        { id: "rt-lr-man-1", hubId: "mangala", waveTime: "22:00", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(19, 13) },
        { id: "rt-lr-kor-1", hubId: "koramangala", waveTime: "22:00", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(25, 14) },
        { id: "rt-lr-ind-1", hubId: "indiranagar", waveTime: "22:05", waveLabel: "Wave 1 (+20 min)", bookedSeats: createWaveSeats(15, 15) },
        { id: "rt-lr-mar-1", hubId: "marathahalli", waveTime: "22:15", waveLabel: "Wave 1 (+30 min)", bookedSeats: createWaveSeats(8, 16) }
      ]
    },
    {
      id: "ev-derby-night",
      title: "Floodlight T20 Showdown",
      artist: "City Strikers vs. Coastal Titans",
      category: "Sports",
      venue: "Central Stadium Bowl",
      pickupGate: "Gate 7 — North Parking Bay",
      date: getFutureDate(16),
      endTime: "23:15",
      expectedSurge: 2.9,
      gradient: "linear-gradient(135deg, #4c0519 0%, #be123c 55%, #f97316 100%)",
      ticketTiers: [
        { id: "stand", name: "East Stand", price: 899 },
        { id: "club", name: "Club Terrace", price: 1999 },
        { id: "box", name: "Hospitality Box", price: 3799 }
      ],
      routes: [
        { id: "rt-dn-mar-1", hubId: "marathahalli", waveTime: "23:30", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(36, 17) },
        { id: "rt-dn-man-1", hubId: "mangala", waveTime: "23:30", waveLabel: "Wave 1 (+15 min)", bookedSeats: createWaveSeats(24, 18) },
        { id: "rt-dn-hsr-1", hubId: "hsr", waveTime: "23:40", waveLabel: "Wave 1 (+25 min)", bookedSeats: createWaveSeats(12, 19) },
        { id: "rt-dn-wfd-1", hubId: "whitefield", waveTime: "23:45", waveLabel: "Wave 1 (+30 min)", bookedSeats: createWaveSeats(20, 20) },
        { id: "rt-dn-heb-1", hubId: "hebbal", waveTime: "23:35", waveLabel: "Wave 1 (+20 min)", bookedSeats: createWaveSeats(17, 21) }
      ]
    }
  ];

  // Ensure route rt-pb-ec-1 displays realistic overflow onto Bus #2
  const ecRoute = events[1].routes.find((r) => r.id === "rt-pb-ec-1");
  if (ecRoute) {
    ecRoute.bookedSeats = Array.from({ length: 40 }, (_, i) => i + 1);
    ecRoute.overflowBooked = 6; // triggers 2 buses needed in allocator!
  }

  const bookings = [
    {
      bookingId: "ED-4821",
      eventId: "ev-neon-nights",
      eventTitle: "Midnight Echoes: Live Arena Tour",
      venue: "Bhartiya Arena Grounds",
      pickupGate: "Gate 3 — Dedicated Shuttle Bay",
      eventDate: events[0].date,
      routeId: "rt-nn-mar-1",
      hubId: "marathahalli",
      hubName: "Marathahalli",
      landmark: "Marathahalli Bridge Bus Bay (Near Kalamandir)",
      autoStand: "24/7 Prepaid & Meter Auto Stand right outside the bay",
      waveTime: "22:45",
      waveLabel: "Wave 1 (+15 min)",
      seats: [12, 13],
      bundleConcert: true,
      concertTier: "General Standing",
      concertTotal: 2398,
      shuttleFarePerSeat: 199,
      shuttleTotal: 398,
      grandTotal: 2796,
      estimatedSavings: 625,
      passengerName: "Karthik Nair",
      phone: "9845012345",
      email: "karthik@example.com",
      paymentMethod: "UPI",
      status: "Confirmed",
      checkedIn: false,
      createdAt: new Date().toISOString()
    }
  ];

  return { events, bookings };
}
