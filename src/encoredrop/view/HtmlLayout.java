package encoredrop.view;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Shared HTML shell, embedded responsive CSS, HTML escaping, URL encoding,
 * and deterministic SVG QR-style matrix generator — 100% pure Java, zero JavaScript.
 */
public final class HtmlLayout {

    private HtmlLayout() {}

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    public static String urlEnc(String s) {
        try {
            return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return "";
        }
    }

    public static String inr(int amount) {
        return "&#8377;" + String.format("%,d", amount);
    }

    public static String wrap(String title, String activeTab, int activeTickets, String bodyHtml) {
        String badge = activeTickets > 0 ? "<span class=\"badge\">" + activeTickets + "</span>" : "";
        return "<!DOCTYPE html><html lang=\"en\"><head>"
            + "<meta charset=\"UTF-8\">"
            + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
            + "<title>" + esc(title) + " &mdash; EncoreDrop (Java)</title>"
            + "<style>" + css() + "</style>"
            + "</head><body>"
            + "<header class=\"site-header\"><div class=\"container header-inner\">"
            + "<a class=\"brand\" href=\"/\"><span class=\"brand-mark\">ED</span><span>Encore<strong>Drop</strong></span></a>"
            + "<nav class=\"nav-links\">"
            + navLink("/", "Concerts", "concerts".equals(activeTab), "")
            + navLink("/calculator", "Fare Compare", "calculator".equals(activeTab), "")
            + navLink("/tickets", "My Tickets", "tickets".equals(activeTab), badge)
            + navLink("/admin", "Admin Hub", "admin".equals(activeTab), "")
            + "</nav>"
            + "<span class=\"mode-pill\">100% Pure Java</span>"
            + "</div></header>"
            + "<main class=\"container\">" + bodyHtml + "</main>"
            + "<footer class=\"site-footer\"><div class=\"container footer-inner\">"
            + "<div><strong>EncoreDrop</strong> &bull; Event-Only Drop-Off Shuttle Service"
            + "<div class=\"small muted\">Built entirely in Java (no JavaScript, no external frameworks).</div></div>"
            + "<div class=\"footer-links\"><a href=\"/\">Concerts</a><a href=\"/calculator\">Fare Compare</a>"
            + "<a href=\"/tickets\">My Tickets</a><a href=\"/admin\">Admin Hub</a></div>"
            + "</div></footer>"
            + "</body></html>";
    }

    private static String navLink(String href, String label, boolean active, String extra) {
        return "<a class=\"nav-btn" + (active ? " active" : "") + "\" href=\"" + href + "\">" + label + extra + "</a>";
    }

    /**
     * Generates a crisp, scannable-style SVG matrix deterministically in pure Java.
     */
    public static String qrSvg(String code) {
        int size = 15;
        long seed = 0L;
        for (int i = 0; i < code.length(); i++) {
            seed = (seed * 31L + code.charAt(i)) & 0xFFFFFFFFL;
        }
        StringBuilder rects = new StringBuilder();
        rects.append(finder(0, 0)).append(finder(size - 5, 0)).append(finder(0, size - 5));

        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if ((r < 6 && c < 6) || (r < 6 && c >= size - 6) || (r >= size - 6 && c < 6)) continue;
                seed = (seed * 1664525L + 1013904223L) & 0xFFFFFFFFL;
                double v = seed / 4294967296.0;
                if (v > 0.48) {
                    rects.append("<rect x=\"").append(c).append("\" y=\"").append(r)
                         .append("\" width=\"1\" height=\"1\" fill=\"#090d16\"/>");
                }
            }
        }
        return "<svg width=\"92\" height=\"92\" viewBox=\"0 0 " + size + " " + size
            + "\" shape-rendering=\"crispEdges\" role=\"img\" aria-label=\"Pass code " + esc(code) + "\">"
            + "<rect width=\"" + size + "\" height=\"" + size + "\" fill=\"#ffffff\"/>"
            + rects + "</svg>";
    }

    private static String finder(int ox, int oy) {
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                if (r == 0 || r == 4 || c == 0 || c == 4 || (r == 2 && c == 2)) {
                    sb.append("<rect x=\"").append(ox + c).append("\" y=\"").append(oy + r)
                      .append("\" width=\"1\" height=\"1\" fill=\"#090d16\"/>");
                }
            }
        }
        return sb.toString();
    }

    private static String css() {
        return ":root{--bg:#090d16;--s1:#121a2b;--s2:#172238;--s3:#1e2c47;--bd:rgba(148,163,184,.2);"
            + "--tx:#f1f5f9;--mu:#94a3b8;--am:#f59e0b;--am2:#fbbf24;--em:#10b981;--dg:#f43f5e}"
            + "*{box-sizing:border-box}body{margin:0;background:radial-gradient(circle at 8% 0%,rgba(245,158,11,.14),transparent 36%),"
            + "radial-gradient(circle at 92% 100%,rgba(16,185,129,.12),transparent 38%),var(--bg);"
            + "color:var(--tx);font-family:system-ui,-apple-system,Segoe UI,Roboto,sans-serif;line-height:1.5;min-height:100vh}"
            + "a{color:inherit;text-decoration:none}h1,h2,h3,h4{margin:0;line-height:1.2;letter-spacing:-.02em}p{margin:0}"
            + ".container{width:min(1160px,92%);margin:0 auto}.muted{color:var(--mu)}.small{font-size:.86rem}.em{color:#34d399}"
            + ".site-header{position:sticky;top:0;z-index:20;background:rgba(9,13,22,.88);backdrop-filter:blur(10px);border-bottom:1px solid var(--bd)}"
            + ".header-inner{display:flex;align-items:center;justify-content:space-between;gap:14px;min-height:66px;flex-wrap:wrap;padding:8px 0}"
            + ".brand{display:inline-flex;align-items:center;gap:10px;font-size:1.25rem;font-weight:600}.brand strong{color:var(--am)}"
            + ".brand-mark{width:36px;height:36px;border-radius:10px;background:linear-gradient(135deg,var(--am),#ea580c);color:#090d16;display:grid;place-items:center;font-weight:800;font-size:.9rem}"
            + ".nav-links{display:flex;gap:6px;background:rgba(255,255,255,.04);border:1px solid var(--bd);padding:4px;border-radius:999px;flex-wrap:wrap}"
            + ".nav-btn{padding:7px 14px;border-radius:999px;color:var(--mu);font-size:.9rem;font-weight:500;display:inline-flex;gap:6px;align-items:center}"
            + ".nav-btn:hover{color:var(--tx)}.nav-btn.active{background:var(--s3);color:#fff}"
            + ".badge{background:var(--am);color:#090d16;font-size:.72rem;font-weight:700;padding:1px 6px;border-radius:999px}"
            + ".mode-pill{font-size:.74rem;font-weight:700;padding:5px 11px;border-radius:999px;border:1px solid rgba(16,185,129,.4);background:rgba(16,185,129,.14);color:#6ee7b7}"
            + ".hero{display:grid;grid-template-columns:1.25fr .9fr;gap:34px;align-items:center;padding:52px 0 36px}"
            + ".eyebrow{display:inline-block;padding:6px 13px;border-radius:999px;font-size:.8rem;font-weight:600;color:var(--am2);background:rgba(245,158,11,.14);border:1px solid rgba(245,158,11,.3);margin-bottom:16px}"
            + ".hero h1{font-size:clamp(2.1rem,4.2vw,3.3rem);margin-bottom:16px}.grad{color:var(--am2)}"
            + ".hero-sub{color:var(--mu);font-size:1.02rem;max-width:58ch;margin-bottom:24px}"
            + ".stats{display:flex;flex-wrap:wrap;gap:10px;margin-top:24px}.stat{background:var(--s1);border:1px solid var(--bd);border-radius:12px;padding:10px 16px;min-width:112px}"
            + ".stat strong{display:block;font-size:1.25rem}.stat span{font-size:.76rem;color:var(--mu)}"
            + ".card{background:var(--s1);border:1px solid var(--bd);border-radius:16px;padding:20px}"
            + ".compare{display:grid;gap:10px;margin:14px 0}.cmp{display:flex;justify-content:space-between;align-items:center;padding:13px 15px;border-radius:12px;border:1px solid var(--bd)}"
            + ".cmp.bad{background:rgba(244,63,94,.08);border-color:rgba(244,63,94,.3)}.cmp.bad strong{color:#fda4af;text-decoration:line-through}"
            + ".cmp.good{background:rgba(16,185,129,.1);border-color:rgba(16,185,129,.35)}.cmp.good strong{color:#34d399}"
            + ".section{padding:36px 0}.section-head{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:flex-end;gap:16px;margin-bottom:22px}"
            + ".btn{display:inline-flex;align-items:center;justify-content:center;gap:6px;padding:10px 18px;border-radius:10px;font:inherit;font-size:.9rem;font-weight:600;border:1px solid transparent;cursor:pointer}"
            + ".btn-primary{background:var(--am);color:#090d16}.btn-primary:hover{background:var(--am2)}"
            + ".btn-outline{background:transparent;color:var(--tx);border-color:var(--bd)}.btn-outline:hover{border-color:var(--am);color:var(--am)}"
            + ".btn-danger{background:rgba(244,63,94,.14);color:#fda4af;border-color:rgba(244,63,94,.35)}"
            + ".btn-em{background:rgba(16,185,129,.16);color:#6ee7b7;border-color:rgba(16,185,129,.35)}.btn-sm{padding:6px 12px;font-size:.82rem}"
            + ".tag{display:inline-block;padding:3px 9px;border-radius:999px;font-size:.72rem;font-weight:700;text-transform:uppercase;letter-spacing:.05em}"
            + ".tag-amber{background:rgba(245,158,11,.15);color:var(--am2);border:1px solid rgba(245,158,11,.3)}"
            + ".tag-emerald{background:rgba(16,185,129,.15);color:#6ee7b7;border:1px solid rgba(16,185,129,.3)}"
            + ".tag-danger{background:rgba(244,63,94,.15);color:#fda4af;border:1px solid rgba(244,63,94,.3)}"
            + ".tag-neutral{background:rgba(148,163,184,.14);color:#cbd5e1;border:1px solid var(--bd)}"
            + ".filter-row{display:flex;flex-wrap:wrap;gap:10px;align-items:center}"
            + "input,select{background:var(--s2);border:1px solid var(--bd);color:var(--tx);border-radius:10px;padding:9px 12px;font:inherit;font-size:.9rem}"
            + "input:focus,select:focus{outline:none;border-color:var(--am)}"
            + ".grid-events{display:grid;grid-template-columns:repeat(auto-fill,minmax(320px,1fr));gap:20px}"
            + ".event-card{background:var(--s1);border:1px solid var(--bd);border-radius:18px;overflow:hidden;display:flex;flex-direction:column}"
            + ".event-banner{padding:18px;min-height:124px;display:flex;flex-direction:column;justify-content:space-between}"
            + ".event-banner h3{font-size:1.25rem;color:#fff;margin-top:10px}.event-body{padding:16px 18px 18px;display:flex;flex-direction:column;gap:12px;flex:1}"
            + ".chips{display:flex;flex-wrap:wrap;gap:6px}.chip{font-size:.75rem;padding:3px 9px;border-radius:999px;background:rgba(255,255,255,.06);border:1px solid var(--bd)}"
            + ".event-foot{margin-top:auto;padding-top:12px;border-top:1px solid var(--bd);display:flex;justify-content:space-between;align-items:center}"
            + ".hub-grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(250px,1fr));gap:14px}"
            + ".form-grid{display:grid;grid-template-columns:1fr 1fr;gap:14px}.fg{display:flex;flex-direction:column;gap:6px;margin-bottom:14px}"
            + ".fg label{font-size:.86rem;font-weight:600;color:#e2e8f0}"
            + ".alert{padding:12px 15px;border-radius:12px;margin-bottom:18px;border:1px solid rgba(244,63,94,.4);background:rgba(244,63,94,.12);color:#fecdd3}"
            + ".alert.ok{border-color:rgba(16,185,129,.4);background:rgba(16,185,129,.12);color:#a7f3d0}"
            + ".wave-list{display:flex;flex-wrap:wrap;gap:8px}.wave-btn{padding:9px 14px;border-radius:11px;border:1px solid var(--bd);background:var(--s2);font-size:.88rem;display:inline-flex;gap:8px;align-items:center}"
            + ".wave-btn.active{border-color:var(--am);background:rgba(245,158,11,.15)}.wave-btn.full{opacity:.5;pointer-events:none}"
            + ".bus-shell{max-width:420px;margin:12px 0;background:#0d1321;border:2px solid var(--bd);border-radius:24px 24px 16px 16px;padding:16px 18px}"
            + ".bus-front{display:flex;justify-content:space-between;padding-bottom:10px;margin-bottom:12px;border-bottom:1px dashed var(--bd);font-size:.74rem;color:var(--mu)}"
            + ".seat-map{display:grid;grid-template-columns:repeat(2,1fr) 26px repeat(2,1fr);gap:8px}"
            + ".seat-lbl{position:relative;display:block;cursor:pointer}.seat-lbl input{position:absolute;opacity:0;width:0;height:0}"
            + ".seat-lbl span{display:grid;place-items:center;height:36px;border-radius:8px;background:var(--s3);border:1px solid var(--bd);font-size:.78rem;font-weight:700}"
            + ".seat-lbl input:checked+span{background:var(--am);border-color:var(--am);color:#090d16}"
            + ".seat-lbl input:disabled+span{background:rgba(244,63,94,.16);border-color:rgba(244,63,94,.3);color:#fda4af;cursor:not-allowed}"
            + ".pass-card{background:linear-gradient(155deg,var(--s2),var(--s1));border:1px solid rgba(148,163,184,.3);border-radius:18px;overflow:hidden;margin-bottom:18px}"
            + ".pass-top{padding:18px 20px;border-bottom:1px dashed var(--bd);display:flex;justify-content:space-between;gap:12px;align-items:flex-start}"
            + ".pass-body{padding:18px 20px;display:grid;grid-template-columns:1fr auto;gap:18px;align-items:center}"
            + ".pass-grid{display:grid;grid-template-columns:1fr 1fr;gap:12px}.pass-grid span{display:block;font-size:.72rem;text-transform:uppercase;color:var(--mu)}.qr{background:#fff;padding:8px;border-radius:12px}"
            + ".pass-tip{margin:0 20px 16px;padding:10px 12px;border-radius:10px;background:rgba(16,185,129,.1);border:1px solid rgba(16,185,129,.25);font-size:.85rem;color:#a7f3d0}"
            + ".pass-foot{padding:12px 20px;background:rgba(9,13,22,.45);border-top:1px solid var(--bd);display:flex;justify-content:space-between;align-items:center;gap:10px;flex-wrap:wrap}"
            + ".kpis{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:14px;margin-bottom:20px}"
            + ".kpi{background:var(--s1);border:1px solid var(--bd);border-radius:14px;padding:16px 18px}.kpi strong{display:block;font-size:1.7rem;margin:4px 0}"
            + ".table-wrap{overflow-x:auto}table{width:100%;border-collapse:collapse;font-size:.88rem;min-width:680px}"
            + "th,td{padding:11px 9px;border-bottom:1px solid var(--bd);text-align:left}th{font-size:.74rem;text-transform:uppercase;color:var(--mu)}"
            + ".bar-track{height:12px;background:var(--s3);border-radius:999px;overflow:hidden;margin:6px 0}.bar-fill{height:100%;border-radius:999px}"
            + ".site-footer{margin-top:46px;border-top:1px solid var(--bd);padding:24px 0}.footer-inner{display:flex;justify-content:space-between;gap:14px;flex-wrap:wrap;align-items:center}.footer-links{display:flex;gap:16px;font-size:.88rem;color:var(--mu)}"
            + ".checks{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:8px}.chk{display:flex;gap:8px;align-items:center;background:var(--s2);border:1px solid var(--bd);border-radius:10px;padding:8px 10px;font-size:.86rem}"
            + "@media(max-width:860px){.hero,.form-grid,.pass-body{grid-template-columns:1fr}.hero{padding-top:28px}}"
            + "@media print{.site-header,.site-footer,.no-print{display:none!important}body{background:#fff;color:#000}.pass-card{background:#fff;border:2px solid #000;color:#000}.pass-tip{background:#f1f5f9;color:#000}}";
    }
}
