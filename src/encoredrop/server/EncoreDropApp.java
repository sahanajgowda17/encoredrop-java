package encoredrop.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import encoredrop.model.Booking;
import encoredrop.service.BookingService;
import encoredrop.view.HtmlLayout;
import encoredrop.view.PageRenderer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * 100% Pure Java Web Application for EncoreDrop.
 * Serves all HTML pages, CSS styling, SVG QR codes, booking forms, fare calculator,
 * and organizer dashboard directly from Java — zero JavaScript files required.
 *
 * Run:
 *   javac -d out src/encoredrop/model/*.java src/encoredrop/service/*.java src/encoredrop/view/*.java src/encoredrop/server/*.java
 *   java -cp out encoredrop.server.EncoreDropApp 8080
 */
public class EncoreDropApp {

    private static final int DEFAULT_PORT = 8080;
    private static final BookingService bookingService = new BookingService();

    public static void main(String[] args) throws IOException {
        int port = DEFAULT_PORT;
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try { port = Integer.parseInt(envPort.trim()); } catch (NumberFormatException ignored) {}
        }
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); } catch (NumberFormatException ignored) {}
        }

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", EncoreDropApp::handleRequest);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("===================================================");
        System.out.println("  EncoreDrop (100% Pure Java Website) is running!");
        System.out.println("  Open in browser: http://localhost:" + port);
        System.out.println("  Press Ctrl+C to stop.");
        System.out.println("===================================================");
    }

    private static void handleRequest(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod().toUpperCase();
        String path = ex.getRequestURI().getPath();
        Map<String, List<String>> query = parseFormEncoded(ex.getRequestURI().getRawQuery());

        try {
            if ("GET".equals(method)) {
                if ("/".equals(path)) {
                    String q = first(query, "q", "");
                    String hub = first(query, "hub", "all");
                    sendHtml(ex, 200, PageRenderer.renderHome(bookingService, q, hub));
                    return;
                }
                if ("/book".equals(path)) {
                    String eventId = first(query, "eventId", "");
                    String hubId = first(query, "hubId", null);
                    String routeId = first(query, "routeId", null);
                    String error = first(query, "error", null);
                    sendHtml(ex, 200, PageRenderer.renderBooking(bookingService, eventId, hubId, routeId, error));
                    return;
                }
                if ("/pass".equals(path)) {
                    String id = first(query, "id", "");
                    boolean ok = "1".equals(first(query, "new", ""));
                    sendHtml(ex, 200, PageRenderer.renderPass(bookingService, bookingService.findBooking(id), ok));
                    return;
                }
                if ("/tickets".equals(path)) {
                    String q = first(query, "q", "");
                    sendHtml(ex, 200, PageRenderer.renderTickets(bookingService, q));
                    return;
                }
                if ("/calculator".equals(path)) {
                    String hub = first(query, "hub", "marathahalli");
                    double surge = parseDouble(first(query, "surge", "2.8"), 2.8);
                    int riders = clamp(parseInt(first(query, "riders", "2"), 2), 1, 6);
                    int auto = parseInt(first(query, "auto", "45"), 45);
                    sendHtml(ex, 200, PageRenderer.renderCalculator(bookingService, hub, surge, riders, auto));
                    return;
                }
                if ("/admin".equals(path)) {
                    String notice = first(query, "notice", null);
                    String error = first(query, "error", null);
                    sendHtml(ex, 200, PageRenderer.renderAdmin(bookingService, notice, error));
                    return;
                }
                sendHtml(ex, 404, HtmlLayout.wrap("Not Found", "", 0,
                    "<section class=\"section\"><div class=\"card\"><h2>Page not found</h2>"
                    + "<a class=\"btn btn-primary\" style=\"margin-top:12px;\" href=\"/\">Go Home</a></div></section>"));
                return;
            }

            if ("POST".equals(method)) {
                Map<String, List<String>> form = parseFormEncoded(readBody(ex));

                if ("/book".equals(path)) {
                    String eventId = first(form, "eventId", "");
                    String routeId = first(form, "routeId", "");
                    try {
                        List<Integer> seats = new ArrayList<>();
                        for (String s : form.getOrDefault("seat", Collections.emptyList())) {
                            seats.add(Integer.parseInt(s));
                        }
                        Booking b = bookingService.createBooking(
                            eventId, routeId, first(form, "tierId", ""),
                            "true".equals(first(form, "bundleConcert", "true")),
                            seats,
                            first(form, "passengerName", ""),
                            first(form, "phone", ""),
                            first(form, "email", ""),
                            first(form, "concertTicketRef", ""),
                            first(form, "paymentMethod", "UPI")
                        );
                        redirect(ex, "/pass?id=" + HtmlLayout.urlEnc(b.getBookingId()) + "&new=1");
                    } catch (Exception err) {
                        String back = "/book?eventId=" + HtmlLayout.urlEnc(eventId)
                            + "&routeId=" + HtmlLayout.urlEnc(routeId)
                            + "&error=" + HtmlLayout.urlEnc(err.getMessage());
                        redirect(ex, back);
                    }
                    return;
                }

                if ("/cancel".equals(path)) {
                    String bookingId = first(form, "bookingId", "");
                    try {
                        bookingService.cancelBooking(bookingId);
                    } catch (Exception ignored) {}
                    redirect(ex, "/tickets");
                    return;
                }

                if ("/checkin".equals(path)) {
                    String bookingId = first(form, "bookingId", "");
                    try {
                        Booking b = bookingService.toggleCheckIn(bookingId);
                        redirect(ex, "/admin?notice=" + HtmlLayout.urlEnc(
                            b.getBookingId() + " marked as " + (b.isCheckedIn() ? "Boarded" : "Pending") + "."));
                    } catch (Exception err) {
                        redirect(ex, "/admin?error=" + HtmlLayout.urlEnc(err.getMessage()));
                    }
                    return;
                }

                if ("/admin/events".equals(path)) {
                    try {
                        bookingService.createEvent(
                            first(form, "title", ""),
                            first(form, "venue", ""),
                            first(form, "pickupGate", ""),
                            first(form, "date", ""),
                            first(form, "endTime", "22:00"),
                            first(form, "category", "Concert"),
                            parseDouble(first(form, "expectedSurge", "3.0"), 3.0),
                            form.getOrDefault("hubId", Collections.emptyList())
                        );
                        redirect(ex, "/admin?notice=" + HtmlLayout.urlEnc("New concert & shuttle waves created!"));
                    } catch (Exception err) {
                        redirect(ex, "/admin?error=" + HtmlLayout.urlEnc(err.getMessage()));
                    }
                    return;
                }

                if ("/admin/reset".equals(path)) {
                    bookingService.reset();
                    redirect(ex, "/admin?notice=" + HtmlLayout.urlEnc("Demo data reset to defaults."));
                    return;
                }
            }

            sendHtml(ex, 405, HtmlLayout.wrap("Method Not Allowed", "", 0,
                "<section class=\"section\"><div class=\"card\"><h2>Method not allowed</h2></div></section>"));
        } catch (Exception e) {
            sendHtml(ex, 500, HtmlLayout.wrap("Server Error", "", 0,
                "<section class=\"section\"><div class=\"alert\">" + HtmlLayout.esc(e.getMessage()) + "</div></section>"));
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Map<String, List<String>> parseFormEncoded(String raw) {
        Map<String, List<String>> map = new LinkedHashMap<>();
        if (raw == null || raw.trim().isEmpty()) return map;
        for (String pair : raw.split("&")) {
            if (pair.isEmpty()) continue;
            int eq = pair.indexOf('=');
            String k = eq >= 0 ? urlDec(pair.substring(0, eq)) : urlDec(pair);
            String v = eq >= 0 ? urlDec(pair.substring(eq + 1)) : "";
            map.computeIfAbsent(k, ignored -> new ArrayList<>()).add(v);
        }
        return map;
    }

    private static String urlDec(String s) {
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return s;
        }
    }

    private static String first(Map<String, List<String>> map, String key, String fallback) {
        List<String> list = map.get(key);
        return (list == null || list.isEmpty()) ? fallback : list.get(0);
    }

    private static int parseInt(String s, int fallback) {
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return fallback; }
    }

    private static double parseDouble(String s, double fallback) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return fallback; }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static void redirect(HttpExchange ex, String location) throws IOException {
        ex.getResponseHeaders().set("Location", location);
        ex.sendResponseHeaders(303, -1);
    }

    private static void sendHtml(HttpExchange ex, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
