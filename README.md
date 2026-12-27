# EncoreDrop — 100% Pure Java Website

A complete **event-only, drop-only concert shuttle booking website** written **entirely in Java** (`JDK 11+`).

- **Zero JavaScript files**
- **Zero separate HTML or CSS files**
- **Zero external frameworks, JARs, or Maven downloads**

Every single page, style rule, SVG QR-style boarding pass, 40-seat bus map, fare comparison calculator, and organizer dashboard is generated and served directly from `.java` classes using the JDK's built-in `com.sun.net.httpserver.HttpServer`.

## Project Structure (Pure Java)
```text
encoredrop-java/
├── src/encoredrop/
│   ├── model/
│   │   ├── DropHub.java
│   │   ├── TicketTier.java
│   │   ├── ShuttleRoute.java
│   │   ├── Event.java
│   │   └── Booking.java
│   ├── service/
│   │   ├── PricingEngine.java
│   │   ├── BusAllocatorService.java
│   │   ├── SeedData.java
│   │   └── BookingService.java      (synchronized seat locking)
│   ├── view/
│   │   ├── HtmlLayout.java          (embedded CSS + pure Java SVG QR generator)
│   │   └── PageRenderer.java        (all 6 web pages rendered in Java)
│   └── server/
│       └── EncoreDropApp.java       (main() HTTP server & GET/POST routes)
├── run.bat                          (Windows one-click compile & run)
└── run.sh                           (macOS/Linux compile & run)
```

## Pages / Routes
- `GET /` — Concerts home, search & hub filter (**Marathahalli**, **Mangala**, etc.), drop-off hub network
- `GET /book?eventId=...&hubId=...&routeId=...` — Hub picker, departure wave selector, interactive checkbox 40-seat bus map, ticket bundling toggle, passenger details
- `POST /book` — Thread-safe seat reservation & redirect to boarding pass
- `GET /pass?id=ED-XXXX` — Printable digital boarding pass with pure-Java SVG QR matrix, drop landmark & auto-stand info
- `GET /tickets` — Searchable My Tickets list with `POST /cancel` (auto-releases seats)
- `GET /calculator` — Cab surge vs. flat shuttle + last-mile auto calculator
- `GET /admin` — Live KPIs, auto-bus allocator (`Math.ceil(booked / 40)`), check-in manifest (`POST /checkin`), add concert (`POST /admin/events`), reset demo (`POST /admin/reset`)

## How to Run
Requires **JDK 11 or newer** (e.g., Eclipse Temurin 21 from https://adoptium.net/).

- **Windows:** Double-click `run.bat`
- **macOS / Linux:** `bash run.sh`
- **Manual:**
  ```bash
  javac -d out src/encoredrop/model/*.java src/encoredrop/service/*.java src/encoredrop/view/*.java src/encoredrop/server/*.java
  java -cp out encoredrop.server.EncoreDropApp 8080
  ```
Then open `http://localhost:8080`.
