/* ==========================================================================
   EncoreDrop — Application Logic (Pure Vanilla JavaScript)
   Modules:
     1. StorageManager      (localStorage persistence)
     2. PricingEngine       (surge cab vs. flat shuttle fare calculations)
     3. BusAllocator        (40-seat fleet sizing & low-demand alerts)
     4. BookingController   (3-step integrated ticket + seat booking flow)
     5. PassRenderer        (digital boarding pass + deterministic SVG QR)
     6. AdminDashboard      (KPIs, route demand table, manifest check-in, new event)
   ========================================================================== */

(() => {
  "use strict";

  const STORAGE_KEY = "encoredrop_state_v1";
  const MAX_SEATS_PER_BOOKING = 6;
  let apiMode = false;
  let activeHubs = [...DROP_HUBS];

  // ---------- 1. Storage & API Manager ----------
  async function apiRequest(path, options = {}) {
    const res = await fetch(path, {
      headers: { "Content-Type": "application/json" },
      ...options
    });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
  }

  function updateBackendBadge() {
    const pill = document.getElementById("backendModePill");
    if (!pill) return;
    if (apiMode) {
      pill.textContent = "Java API Live";
      pill.classList.add("java-live");
      pill.title = "Connected to EncoreDrop Java HTTP Server";
    } else {
      pill.textContent = "Browser Mode";
      pill.classList.remove("java-live");
      pill.title = "Running offline with browser localStorage";
    }
  }

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (!raw) return buildSeedState();
      const parsed = JSON.parse(raw);
      if (!parsed || !Array.isArray(parsed.events) || !Array.isArray(parsed.bookings)) {
        return buildSeedState();
      }
      return parsed;
    } catch {
      return buildSeedState();
    }
  }

  let state = loadState();

  function saveState() {
    if (apiMode) return;
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore storage quota errors in restricted browsing modes
    }
  }

  function applyServerState(serverState) {
    if (Array.isArray(serverState.hubs) && serverState.hubs.length > 0) {
      activeHubs = serverState.hubs;
    }
    state = {
      events: serverState.events || [],
      bookings: serverState.bookings || []
    };
  }

  function getHub(hubId) {
    return activeHubs.find((h) => h.id === hubId) || activeHubs[0];
  }

  function getEvent(eventId) {
    return state.events.find((e) => e.id === eventId);
  }

  function formatINR(amount) {
    return "₹" + Math.round(amount).toLocaleString("en-IN");
  }

  function formatDate(isoDate) {
    if (!isoDate) return "";
    const d = new Date(isoDate + "T00:00:00");
    return d.toLocaleDateString("en-IN", { weekday: "short", day: "numeric", month: "short" });
  }

  function escapeHtml(str) {
    return String(str ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#39;");
  }

  // ---------- 2. Pricing Engine ----------
  const PricingEngine = {
    estimateSurgeCabTotal(hub, surgeMultiplier, passengerCount) {
      const cabsNeeded = Math.ceil(passengerCount / 4);
      return Math.round(hub.baseCabFare * surgeMultiplier * cabsNeeded);
    },
    estimateShuttleTotal(hub, passengerCount, autoFarePerGroup = 0) {
      const cabsForAuto = Math.ceil(passengerCount / 3);
      return hub.baseFare * passengerCount + autoFarePerGroup * cabsForAuto;
    },
    estimateSavingsForBooking(hub, surgeMultiplier, seatCount) {
      const cabFare = this.estimateSurgeCabTotal(hub, surgeMultiplier, seatCount);
      const shuttleFare = hub.baseFare * seatCount;
      return Math.max(0, cabFare - shuttleFare);
    }
  };

  // ---------- 3. Bus Allocator ----------
  const BusAllocator = {
    getBookedCount(route) {
      return (route.bookedSeats?.length || 0) + (route.overflowBooked || 0);
    },
    calculate(route) {
      const booked = this.getBookedCount(route);
      const busesNeeded = Math.max(1, Math.ceil(booked / BUS_CAPACITY));
      const totalCapacity = busesNeeded * BUS_CAPACITY;
      const availableOnCurrentBus = Math.max(0, BUS_CAPACITY - (route.bookedSeats?.length || 0));
      const utilizationPct = Math.min(100, Math.round((booked / totalCapacity) * 100));

      let status = "On Track";
      let tone = "emerald";
      if (booked === totalCapacity) {
        status = "Sold Out";
        tone = "danger";
      } else if (booked < LOW_DEMAND_THRESHOLD) {
        status = "Low Demand — Merge Candidate";
        tone = "neutral";
      } else if (busesNeeded > 1) {
        status = `Extra Bus Dispatched (${busesNeeded})`;
        tone = "amber";
      } else if (utilizationPct >= 80) {
        status = "Filling Fast";
        tone = "amber";
      }

      return { booked, busesNeeded, totalCapacity, availableOnCurrentBus, utilizationPct, status, tone };
    }
  };

  // ---------- UI Helpers ----------
  function showToast(message, type = "success") {
    const container = document.getElementById("toastContainer");
    const toast = document.createElement("div");
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => {
      toast.style.opacity = "0";
      toast.style.transform = "translateY(8px)";
      toast.style.transition = "all 0.2s ease";
      setTimeout(() => toast.remove(), 220);
    }, 3200);
  }

  function openModal(id) {
    const el = document.getElementById(id);
    if (el) el.hidden = false;
  }

  function closeModal(id) {
    const el = document.getElementById(id);
    if (el) el.hidden = true;
  }

  function switchView(viewName) {
    document.querySelectorAll(".view").forEach((v) => v.classList.remove("active"));
    const target = document.getElementById(`view-${viewName}`);
    if (target) target.classList.add("active");

    document.querySelectorAll(".nav-btn").forEach((b) => {
      b.classList.toggle("active", b.dataset.view === viewName);
    });

    if (viewName === "tickets") renderTickets();
    if (viewName === "admin") renderAdmin();
    if (viewName === "calculator") updateCalculator();
    window.scrollTo({ top: 0, behavior: "smooth" });
  }

  // Deterministic pseudo-QR SVG generator (pure JS, no libraries)
  function generateQrSvg(code) {
    const size = 15;
    let seed = 0;
    for (let i = 0; i < code.length; i++) {
      seed = (seed * 31 + code.charCodeAt(i)) >>> 0;
    }
    const nextRand = () => {
      seed = (seed * 1664525 + 1013904223) >>> 0;
      return seed / 4294967296;
    };

    const drawFinder = (ox, oy) => {
      const cells = [];
      for (let r = 0; r < 5; r++) {
        for (let c = 0; c < 5; c++) {
          const border = r === 0 || r === 4 || c === 0 || c === 4;
          const center = r === 2 && c === 2;
          if (border || center) {
            cells.push(`<rect x="${ox + c}" y="${oy + r}" width="1" height="1" fill="#090d16"/>`);
          }
        }
      }
      return cells.join("");
    };

    let rects =
      drawFinder(0, 0) +
      drawFinder(size - 5, 0) +
      drawFinder(0, size - 5);

    for (let r = 0; r < size; r++) {
      for (let c = 0; c < size; c++) {
        const inTopLeft = r < 6 && c < 6;
        const inTopRight = r < 6 && c >= size - 6;
        const inBottomLeft = r >= size - 6 && c < 6;
        if (inTopLeft || inTopRight || inBottomLeft) continue;
        if (nextRand() > 0.48) {
          rects += `<rect x="${c}" y="${r}" width="1" height="1" fill="#090d16"/>`;
        }
      }
    }

    return `<svg width="86" height="86" viewBox="0 0 ${size} ${size}" shape-rendering="crispEdges" role="img" aria-label="Boarding code ${escapeHtml(code)}">
      <rect width="${size}" height="${size}" fill="#ffffff"/>
      ${rects}
    </svg>`;
  }

  // ---------- Concerts & Hubs Rendering ----------
  function populateHubDropdowns() {
    const hubFilter = document.getElementById("hubFilter");
    const calcHub = document.getElementById("calcHub");
    const newEvHubs = document.getElementById("newEvHubs");

    hubFilter.innerHTML =
      `<option value="all">All drop-off hubs</option>` +
      activeHubs.map((h) => `<option value="${h.id}">${escapeHtml(h.name)}</option>`).join("");

    calcHub.innerHTML = activeHubs.map(
      (h) => `<option value="${h.id}">${escapeHtml(h.name)} (${h.distanceKm} km &bull; ${formatINR(h.baseFare)})</option>`
    ).join("");

    newEvHubs.innerHTML = activeHubs.map(
      (h, idx) => `
      <label class="check-pill">
        <input type="checkbox" value="${h.id}" ${idx < 4 ? "checked" : ""} />
        <span>${escapeHtml(h.name)}</span>
      </label>`
    ).join("");
  }

  function updateHeroStats() {
    const totalBooked = state.events.reduce(
      (sum, ev) => sum + ev.routes.reduce((rs, rt) => rs + BusAllocator.getBookedCount(rt), 0),
      0
    );
    document.getElementById("statEvents").textContent = state.events.length;
    document.getElementById("statHubs").textContent = activeHubs.length;
    document.getElementById("statBooked").textContent = totalBooked.toLocaleString("en-IN");

    const activeTickets = state.bookings.filter((b) => b.status === "Confirmed").length;
    const badge = document.getElementById("ticketCountBadge");
    badge.textContent = activeTickets;
    badge.hidden = activeTickets === 0;
  }

  function renderEvents() {
    const query = document.getElementById("searchInput").value.trim().toLowerCase();
    const hubVal = document.getElementById("hubFilter").value;
    const catVal = document.getElementById("categoryFilter").value;

    const filtered = state.events.filter((ev) => {
      const eventHubIds = [...new Set(ev.routes.map((r) => r.hubId))];
      const hubNames = eventHubIds.map((id) => getHub(id).name.toLowerCase()).join(" ");
      const matchesQuery =
        !query ||
        ev.title.toLowerCase().includes(query) ||
        ev.artist.toLowerCase().includes(query) ||
        ev.venue.toLowerCase().includes(query) ||
        hubNames.includes(query);
      const matchesHub = hubVal === "all" || eventHubIds.includes(hubVal);
      const matchesCat = catVal === "all" || ev.category === catVal;
      return matchesQuery && matchesHub && matchesCat;
    });

    const grid = document.getElementById("eventGrid");
    const empty = document.getElementById("emptyEvents");

    if (filtered.length === 0) {
      grid.innerHTML = "";
      empty.hidden = false;
      return;
    }

    empty.hidden = true;
    grid.innerHTML = filtered
      .map((ev) => {
        const uniqueHubIds = [...new Set(ev.routes.map((r) => r.hubId))];
        const minFare = Math.min(...uniqueHubIds.map((id) => getHub(id).baseFare));
        const totalSeatsLeft = ev.routes.reduce(
          (sum, rt) => sum + BusAllocator.calculate(rt).availableOnCurrentBus,
          0
        );

        return `
        <article class="event-card">
          <div class="event-banner" style="background: ${ev.gradient};">
            <div class="banner-top">
              <span class="tag tag-amber">${escapeHtml(ev.category)}</span>
              <span class="surge-badge">~${ev.expectedSurge.toFixed(1)}&times; Cab Surge Expected</span>
            </div>
            <h3>${escapeHtml(ev.title)}</h3>
          </div>
          <div class="event-body">
            <div class="event-meta">
              <div><strong>${escapeHtml(ev.artist)}</strong></div>
              <div>&#128197; ${formatDate(ev.date)} &bull; Ends ${escapeHtml(ev.endTime)}</div>
              <div>&#128205; ${escapeHtml(ev.venue)} &bull; ${escapeHtml(ev.pickupGate)}</div>
              <div class="emerald-text small">${totalSeatsLeft} seats open across ${ev.routes.length} departure waves</div>
            </div>
            <div class="hub-chips">
              ${uniqueHubIds
                .slice(0, 5)
                .map((id) => `<span class="hub-chip">${escapeHtml(getHub(id).name)}</span>`)
                .join("")}
              ${uniqueHubIds.length > 5 ? `<span class="hub-chip">+${uniqueHubIds.length - 5} more</span>` : ""}
            </div>
            <div class="event-footer">
              <div class="price-block">
                <span>Drop shuttle from</span>
                <strong>${formatINR(minFare)}</strong>
              </div>
              <button class="btn btn-primary" type="button" data-book-event="${ev.id}">
                Book Ticket / Shuttle
              </button>
            </div>
          </div>
        </article>`;
      })
      .join("");
  }

  function renderHubNetwork() {
    const grid = document.getElementById("hubNetworkGrid");
    grid.innerHTML = activeHubs.map(
      (h) => `
      <div class="hub-card">
        <div class="hub-card-top">
          <h4>${escapeHtml(h.name)}</h4>
          <span class="hub-fare">${formatINR(h.baseFare)}</span>
        </div>
        <div class="small muted">${escapeHtml(h.zone)} Zone &bull; ~${h.distanceKm} km &bull; ${h.estMins} min</div>
        <div class="small">${escapeHtml(h.landmark)}</div>
        <div class="hub-auto">&#128763; ${escapeHtml(h.autoStand)}</div>
      </div>`
    ).join("");
  }

  // ---------- Calculator ----------
  function updateCalculator() {
    const hub = getHub(document.getElementById("calcHub").value);
    const surge = parseFloat(document.getElementById("calcSurge").value);
    const passengers = parseInt(document.getElementById("calcPassengers").value, 10);
    const autoPerRide = parseInt(document.getElementById("calcAuto").value, 10);

    document.getElementById("calcSurgeLabel").textContent = `${surge.toFixed(1)}×`;
    document.getElementById("calcPassLabel").textContent = `${passengers} ${passengers === 1 ? "rider" : "riders"}`;

    const cabsNeeded = Math.ceil(passengers / 4);
    const autosNeeded = Math.ceil(passengers / 3);
    const cabTotal = PricingEngine.estimateSurgeCabTotal(hub, surge, passengers);
    const shuttleTotal = PricingEngine.estimateShuttleTotal(hub, passengers, autoPerRide);
    const savings = cabTotal - shuttleTotal;
    const maxVal = Math.max(cabTotal, shuttleTotal, 1);

    document.getElementById("calcCabCount").textContent = `${cabsNeeded} ${cabsNeeded === 1 ? "cab" : "cabs"}`;
    document.getElementById("calcCabTotal").textContent = formatINR(cabTotal);
    document.getElementById("calcCabBar").style.width = `${Math.round((cabTotal / maxVal) * 100)}%`;
    document.getElementById("calcCabNote").textContent = `Based on ${formatINR(hub.baseCabFare)} base fare × ${surge.toFixed(1)}× surge × ${cabsNeeded} cab(s).`;

    document.getElementById("calcShuttleTotal").textContent = formatINR(shuttleTotal);
    document.getElementById("calcShuttleBar").style.width = `${Math.round((shuttleTotal / maxVal) * 100)}%`;
    document.getElementById("calcShuttleNote").textContent = `${passengers} × ${formatINR(hub.baseFare)} shuttle to ${hub.name} + ${autosNeeded} auto(s) (${formatINR(autoPerRide * autosNeeded)}).`;

    document.getElementById("calcCabPerPerson").textContent = formatINR(cabTotal / passengers);
    document.getElementById("calcShuttlePerPerson").textContent = formatINR(shuttleTotal / passengers);
    document.getElementById("calcSavingsTotal").textContent = savings >= 0 ? formatINR(savings) : "-" + formatINR(Math.abs(savings));

    const winner = document.getElementById("calcWinnerBanner");
    if (savings > 0) {
      const pct = Math.round((savings / cabTotal) * 100);
      winner.className = "calc-winner";
      winner.innerHTML = `<strong>EncoreDrop saves you ${formatINR(savings)} (${pct}% cheaper)</strong>
        <p class="small muted">Guaranteed departure seat to ${escapeHtml(hub.name)} with zero surge wait time.</p>`;
    } else {
      winner.className = "calc-winner cab-wins";
      winner.innerHTML = `<strong>Splitting a low-surge cab is cheaper right now</strong>
        <p class="small muted">However, post-concert cab waits still spike—a guaranteed shuttle seat ensures you get out on time.</p>`;
    }
  }

  // ---------- 4. Booking Controller (3-Step Flow) ----------
  const bookingDraft = {
    step: 1,
    eventId: null,
    bundleConcert: true,
    tierId: null,
    hubId: null,
    routeId: null,
    selectedSeats: []
  };

  function openBookingModal(eventId, preferredHubId = null) {
    const ev = getEvent(eventId);
    if (!ev) return;

    bookingDraft.step = 1;
    bookingDraft.eventId = ev.id;
    bookingDraft.bundleConcert = true;
    bookingDraft.tierId = ev.ticketTiers[0].id;
    bookingDraft.selectedSeats = [];

    const availableHubIds = [...new Set(ev.routes.map((r) => r.hubId))];
    bookingDraft.hubId =
      preferredHubId && availableHubIds.includes(preferredHubId)
        ? preferredHubId
        : availableHubIds[0];

    const matchingRoutes = ev.routes.filter((r) => r.hubId === bookingDraft.hubId);
    const firstOpen = matchingRoutes.find((r) => BusAllocator.calculate(r).availableOnCurrentBus > 0) || matchingRoutes[0];
    bookingDraft.routeId = firstOpen ? firstOpen.id : null;

    document.getElementById("bookingEventTag").textContent = ev.category;
    document.getElementById("bookingModalTitle").textContent = ev.title;
    document.getElementById("bookingEventMeta").textContent = `${formatDate(ev.date)} • ${ev.venue} • Pickup: ${ev.pickupGate}`;
    document.getElementById("bundleConcertToggle").checked = true;

    renderBookingStep1();
    setBookingStep(1);
    openModal("bookingModal");
  }

  function renderBookingStep1() {
    const ev = getEvent(bookingDraft.eventId);
    if (!ev) return;

    const tierGroup = document.getElementById("concertTierGroup");
    tierGroup.hidden = !bookingDraft.bundleConcert;
    document.getElementById("externalTicketGroup").hidden = bookingDraft.bundleConcert;

    document.getElementById("concertTierGrid").innerHTML = ev.ticketTiers
      .map(
        (t) => `
      <button type="button" class="option-card ${bookingDraft.tierId === t.id ? "selected" : ""}" data-select-tier="${t.id}">
        <div class="option-card-top">
          <strong>${escapeHtml(t.name)}</strong>
          <span class="option-price">${formatINR(t.price)}</span>
        </div>
        <span class="small muted">Per attendee &bull; Concert entry</span>
      </button>`
      )
      .join("");

    const uniqueHubIds = [...new Set(ev.routes.map((r) => r.hubId))];
    document.getElementById("bookingHubGrid").innerHTML = uniqueHubIds
      .map((hid) => {
        const h = getHub(hid);
        const estCab = PricingEngine.estimateSurgeCabTotal(h, ev.expectedSurge, 1);
        return `
        <button type="button" class="option-card ${bookingDraft.hubId === hid ? "selected" : ""}" data-select-hub="${hid}">
          <div class="option-card-top">
            <strong>${escapeHtml(h.name)}</strong>
            <span class="option-price">${formatINR(h.baseFare)}</span>
          </div>
          <span class="small muted">${h.estMins} min &bull; Est. cab ${formatINR(estCab)}</span>
        </button>`;
      })
      .join("");

    const waves = ev.routes.filter((r) => r.hubId === bookingDraft.hubId);
    document.getElementById("bookingWaveGrid").innerHTML = waves
      .map((rt) => {
        const stats = BusAllocator.calculate(rt);
        const full = stats.availableOnCurrentBus === 0;
        return `
        <button type="button" class="option-card ${bookingDraft.routeId === rt.id ? "selected" : ""}" data-select-wave="${rt.id}" ${full ? "disabled" : ""}>
          <div class="option-card-top">
            <strong>${escapeHtml(rt.waveTime)}</strong>
            <span class="tag ${full ? "tag-danger" : "tag-emerald"}">${full ? "Bus Full" : `${stats.availableOnCurrentBus} left`}</span>
          </div>
          <span class="small muted">${escapeHtml(rt.waveLabel)}</span>
        </button>`;
      })
      .join("");

    updateBookingLiveTotals();
  }

  function renderSeatMap() {
    const ev = getEvent(bookingDraft.eventId);
    const route = ev.routes.find((r) => r.id === bookingDraft.routeId);
    const hub = getHub(bookingDraft.hubId);
    const stats = BusAllocator.calculate(route);

    document.getElementById("seatBusLabel").textContent = `Bus #${stats.busesNeeded} — Express Drop to ${hub.name}`;
    document.getElementById("seatWaveSummary").textContent = `${ev.pickupGate} • Departs ${route.waveTime} (${route.waveLabel})`;

    const map = document.getElementById("seatMap");
    let html = "";
    for (let row = 0; row < 10; row++) {
      for (let col = 0; col < 4; col++) {
        if (col === 2) html += `<div class="aisle-gap" aria-hidden="true"></div>`;
        const seatNo = row * 4 + col + 1;
        const isBooked = route.bookedSeats.includes(seatNo);
        const isSelected = bookingDraft.selectedSeats.includes(seatNo);
        html += `<button type="button" class="seat-btn ${isSelected ? "selected" : ""}"
          data-seat="${seatNo}" ${isBooked ? "disabled" : ""}
          aria-label="Seat ${seatNo} ${isBooked ? "booked" : isSelected ? "selected" : "available"}">
          ${seatNo}
        </button>`;
      }
    }
    map.innerHTML = html;
    updateBookingLiveTotals();
  }

  function getBookingTotals() {
    const ev = getEvent(bookingDraft.eventId);
    const hub = getHub(bookingDraft.hubId);
    const seatCount = bookingDraft.selectedSeats.length || (bookingDraft.step === 1 ? 1 : 0);
    const tier = ev.ticketTiers.find((t) => t.id === bookingDraft.tierId) || ev.ticketTiers[0];
    const concertTotal = bookingDraft.bundleConcert ? tier.price * seatCount : 0;
    const shuttleTotal = hub.baseFare * seatCount;
    const grandTotal = concertTotal + shuttleTotal;
    const savings = PricingEngine.estimateSavingsForBooking(hub, ev.expectedSurge, seatCount);
    return { ev, hub, tier, seatCount, concertTotal, shuttleTotal, grandTotal, savings };
  }

  function updateBookingLiveTotals() {
    const { grandTotal, savings, seatCount } = getBookingTotals();
    document.getElementById("bookingLiveTotal").textContent = formatINR(grandTotal);
    const savEl = document.getElementById("bookingLiveSavings");
    savEl.textContent =
      seatCount > 0 && savings > 0
        ? `Saves ~${formatINR(savings)} vs. surge cab`
        : "";
  }

  function renderCheckoutSummary() {
    const { ev, hub, tier, seatCount, concertTotal, shuttleTotal, grandTotal, savings } = getBookingTotals();
    const route = ev.routes.find((r) => r.id === bookingDraft.routeId);
    document.getElementById("checkoutSummary").innerHTML = `
      <h4>Booking Summary</h4>
      <div class="summary-row"><span class="muted">Event</span><strong>${escapeHtml(ev.title)}</strong></div>
      <div class="summary-row"><span class="muted">Drop-Off Hub</span><strong>${escapeHtml(hub.name)}</strong></div>
      <div class="summary-row"><span class="muted">Departure</span><strong>${escapeHtml(route.waveTime)} (${escapeHtml(route.waveLabel)})</strong></div>
      <div class="summary-row"><span class="muted">Seats Selected</span><strong>${bookingDraft.selectedSeats.join(", ")} (${seatCount})</strong></div>
      ${
        bookingDraft.bundleConcert
          ? `<div class="summary-row"><span class="muted">${escapeHtml(tier.name)} &times; ${seatCount}</span><span>${formatINR(concertTotal)}</span></div>`
          : `<div class="summary-row"><span class="muted">Concert Entry</span><span class="small muted">Own ticket</span></div>`
      }
      <div class="summary-row"><span class="muted">Shuttle Fare &times; ${seatCount}</span><span>${formatINR(shuttleTotal)}</span></div>
      <div class="summary-row total"><span>Total Payable</span><span>${formatINR(grandTotal)}</span></div>
      <div class="summary-row emerald-text small"><span>Est. Savings vs. Surge Cab</span><strong>${formatINR(savings)}</strong></div>
    `;
    updateBookingLiveTotals();
  }

  function setBookingStep(step) {
    bookingDraft.step = step;
    document.querySelectorAll(".booking-step").forEach((el) => {
      el.hidden = el.id !== `step-${step}`;
    });
    document.querySelectorAll("#bookingStepper .step").forEach((el) => {
      const s = parseInt(el.dataset.step, 10);
      el.classList.toggle("active", s === step);
      el.classList.toggle("done", s < step);
    });

    const backBtn = document.getElementById("bookingBackBtn");
    const nextBtn = document.getElementById("bookingNextBtn");
    backBtn.hidden = step === 1;
    if (step === 1) nextBtn.textContent = "Select Seats →";
    if (step === 2) nextBtn.textContent = "Continue to Details →";
    if (step === 3) nextBtn.textContent = "Confirm & Issue Pass";

    if (step === 2) renderSeatMap();
    if (step === 3) renderCheckoutSummary();
    updateBookingLiveTotals();
  }

  async function finalizeBooking() {
    const name = document.getElementById("custName").value.trim();
    const phone = document.getElementById("custPhone").value.trim();
    const email = document.getElementById("custEmail").value.trim();
    const extRef = document.getElementById("extTicketRef").value.trim();
    const payMethod = document.querySelector('input[name="payMethod"]:checked')?.value || "UPI";

    if (!name) {
      showToast("Please enter passenger full name.", "error");
      document.getElementById("custName").focus();
      return;
    }
    if (phone.replace(/\D/g, "").length < 8) {
      showToast("Please enter a valid mobile number.", "error");
      document.getElementById("custPhone").focus();
      return;
    }

    const { ev, hub, tier, concertTotal, shuttleTotal, grandTotal, savings } = getBookingTotals();
    const route = ev.routes.find((r) => r.id === bookingDraft.routeId);
    let newBooking;

    if (apiMode) {
      try {
        const resp = await apiRequest("/api/bookings", {
          method: "POST",
          body: JSON.stringify({
            eventId: ev.id,
            routeId: route.id,
            tierId: bookingDraft.tierId,
            bundleConcert: bookingDraft.bundleConcert,
            seats: [...bookingDraft.selectedSeats],
            passengerName: name,
            phone,
            email,
            concertTicketRef: extRef,
            paymentMethod: payMethod
          })
        });
        applyServerState(resp.state);
        newBooking = resp.booking;
      } catch (err) {
        showToast(err.message, "error");
        setBookingStep(2);
        return;
      }
    } else {
      // Double-check seats are still free
      const conflict = bookingDraft.selectedSeats.find((s) => route.bookedSeats.includes(s));
      if (conflict) {
        showToast(`Seat ${conflict} was just taken. Please pick another seat.`, "error");
        setBookingStep(2);
        return;
      }

      route.bookedSeats.push(...bookingDraft.selectedSeats);
      route.bookedSeats.sort((a, b) => a - b);

      const bookingId = "ED-" + Math.floor(1000 + Math.random() * 9000);
      newBooking = {
        bookingId,
        eventId: ev.id,
        eventTitle: ev.title,
        venue: ev.venue,
        pickupGate: ev.pickupGate,
        eventDate: ev.date,
        routeId: route.id,
        hubId: hub.id,
        hubName: hub.name,
        landmark: hub.landmark,
        autoStand: hub.autoStand,
        waveTime: route.waveTime,
        waveLabel: route.waveLabel,
        seats: [...bookingDraft.selectedSeats].sort((a, b) => a - b),
        bundleConcert: bookingDraft.bundleConcert,
        concertTier: bookingDraft.bundleConcert ? tier.name : null,
        concertTicketRef: !bookingDraft.bundleConcert && extRef ? extRef : null,
        concertTotal,
        shuttleFarePerSeat: hub.baseFare,
        shuttleTotal,
        grandTotal,
        estimatedSavings: savings,
        passengerName: name,
        phone,
        email,
        paymentMethod: payMethod,
        status: "Confirmed",
        checkedIn: false,
        createdAt: new Date().toISOString()
      };

      state.bookings.unshift(newBooking);
      saveState();
    }

    closeModal("bookingModal");
    document.getElementById("passengerForm").reset();
    document.querySelectorAll(".pay-pill").forEach((p, idx) => p.classList.toggle("active", idx === 0));
    updateHeroStats();
    renderEvents();
    openPassModal(newBooking);
    showToast(`Boarding pass ${newBooking.bookingId} confirmed!`);
  }

  // ---------- 5. Pass Renderer ----------
  let activePassBooking = null;

  function buildPassHtml(b, includeActions = true) {
    const isCancelled = b.status === "Cancelled";
    return `
      <div class="pass-card ${isCancelled ? "cancelled" : ""}">
        <div class="pass-top">
          <div>
            <div class="pass-code">${escapeHtml(b.bookingId)}</div>
            <h4 style="margin-top:4px;">${escapeHtml(b.eventTitle)}</h4>
            <p class="small muted">${formatDate(b.eventDate)} &bull; ${escapeHtml(b.venue)}</p>
          </div>
          <span class="tag ${isCancelled ? "tag-danger" : b.checkedIn ? "tag-emerald" : "tag-amber"}">
            ${isCancelled ? "Cancelled" : b.checkedIn ? "Boarded" : "Confirmed"}
          </span>
        </div>
        <div class="pass-body">
          <div class="pass-grid">
            <div class="pass-field"><span>Passenger</span><strong>${escapeHtml(b.passengerName)}</strong></div>
            <div class="pass-field"><span>Drop-Off Hub</span><strong>${escapeHtml(b.hubName)}</strong></div>
            <div class="pass-field"><span>Departure Wave</span><strong>${escapeHtml(b.waveTime)}</strong></div>
            <div class="pass-field"><span>Bus Seat(s)</span><strong>${b.seats.join(", ")}</strong></div>
            <div class="pass-field"><span>Pickup Gate</span><strong>${escapeHtml(b.pickupGate)}</strong></div>
            <div class="pass-field"><span>Total Paid</span><strong>${formatINR(b.grandTotal)} ${b.bundleConcert ? "(incl. show)" : "(shuttle)"}</strong></div>
          </div>
          <div class="qr-box">${generateQrSvg(b.bookingId)}</div>
        </div>
        <div class="pass-tip">
          <strong>Drop Landmark:</strong> ${escapeHtml(b.landmark)}<br />
          <strong>Last-Mile Auto:</strong> ${escapeHtml(b.autoStand)}
        </div>
        ${
          includeActions
            ? `<div class="pass-actions">
                <span class="small emerald-text">${isCancelled ? "Seats released back to route" : `Est. saved ${formatINR(b.estimatedSavings)} vs. cab surge`}</span>
                <div style="display:flex; gap:8px;">
                  <button class="btn btn-sm btn-outline" type="button" data-view-pass="${b.bookingId}">View Pass</button>
                  ${
                    !isCancelled
                      ? `<button class="btn btn-sm btn-danger" type="button" data-cancel-booking="${b.bookingId}">Cancel</button>`
                      : ""
                  }
                </div>
              </div>`
            : ""
        }
      </div>`;
  }

  function openPassModal(booking) {
    activePassBooking = booking;
    document.getElementById("passModalContent").innerHTML = buildPassHtml(booking, false);
    openModal("passModal");
  }

  function renderTickets() {
    const q = document.getElementById("ticketSearchInput").value.trim().toLowerCase();
    const list = state.bookings.filter(
      (b) =>
        !q ||
        b.bookingId.toLowerCase().includes(q) ||
        b.passengerName.toLowerCase().includes(q) ||
        b.hubName.toLowerCase().includes(q) ||
        b.eventTitle.toLowerCase().includes(q)
    );

    const container = document.getElementById("ticketsList");
    const empty = document.getElementById("emptyTickets");
    if (list.length === 0) {
      container.innerHTML = "";
      empty.hidden = false;
      return;
    }
    empty.hidden = true;
    container.innerHTML = list.map((b) => buildPassHtml(b, true)).join("");
  }

  async function cancelBooking(bookingId) {
    const b = state.bookings.find((x) => x.bookingId === bookingId);
    if (!b || b.status === "Cancelled") return;
    if (!confirm(`Cancel booking ${bookingId} for ${b.hubName}? Seats ${b.seats.join(", ")} will be released.`)) {
      return;
    }

    if (apiMode) {
      try {
        const resp = await apiRequest(`/api/bookings/${encodeURIComponent(bookingId)}/cancel`, { method: "POST" });
        applyServerState(resp.state);
      } catch (err) {
        showToast(err.message, "error");
        return;
      }
    } else {
      b.status = "Cancelled";
      const ev = getEvent(b.eventId);
      const route = ev?.routes.find((r) => r.id === b.routeId);
      if (route) {
        route.bookedSeats = route.bookedSeats.filter((s) => !b.seats.includes(s));
      }
      saveState();
    }

    updateHeroStats();
    renderEvents();
    renderTickets();
    showToast(`Booking ${bookingId} cancelled. Seats returned to pool.`, "info");
  }

  function downloadPassText(b) {
    const lines = [
      "ENCOREDROP — EVENT SHUTTLE BOARDING PASS",
      "========================================",
      `Booking ID   : ${b.bookingId}`,
      `Status       : ${b.status}`,
      `Passenger    : ${b.passengerName} (${b.phone})`,
      `Event        : ${b.eventTitle}`,
      `Date         : ${formatDate(b.eventDate)}`,
      `Venue        : ${b.venue}`,
      `Pickup Gate  : ${b.pickupGate}`,
      `Departure    : ${b.waveTime} (${b.waveLabel})`,
      `Drop-Off Hub : ${b.hubName}`,
      `Landmark     : ${b.landmark}`,
      `Auto Stand   : ${b.autoStand}`,
      `Seat(s)      : ${b.seats.join(", ")}`,
      `Concert Pass : ${b.bundleConcert ? b.concertTier + " (Included)" : b.concertTicketRef || "Own ticket"}`,
      `Total Paid   : ${formatINR(b.grandTotal)} via ${b.paymentMethod}`,
      `Est. Savings : ${formatINR(b.estimatedSavings)} vs. post-concert cab surge`,
      "========================================",
      "Show this code at the exit gate to board."
    ];
    const blob = new Blob([lines.join("\n")], { type: "text/plain" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `EncoreDrop-${b.bookingId}.txt`;
    a.click();
    URL.revokeObjectURL(url);
  }

  // ---------- 6. Admin Dashboard ----------
  function renderAdmin() {
    const evFilterSelect = document.getElementById("adminEventFilter");
    const currentFilter = evFilterSelect.value || "all";
    evFilterSelect.innerHTML =
      `<option value="all">All events</option>` +
      state.events.map((e) => `<option value="${e.id}">${escapeHtml(e.title)}</option>`).join("");
    evFilterSelect.value = state.events.some((e) => e.id === currentFilter) ? currentFilter : "all";

    let totalPassengers = 0;
    let totalBuses = 0;
    let totalRoutes = 0;
    let estRiderSavings = 0;

    const routeRows = [];
    state.events.forEach((ev) => {
      if (evFilterSelect.value !== "all" && ev.id !== evFilterSelect.value) return;
      ev.routes.forEach((rt) => {
        totalRoutes++;
        const hub = getHub(rt.hubId);
        const stats = BusAllocator.calculate(rt);
        totalPassengers += stats.booked;
        totalBuses += stats.busesNeeded;
        estRiderSavings += PricingEngine.estimateSavingsForBooking(hub, ev.expectedSurge, stats.booked);
        routeRows.push({ ev, rt, hub, stats });
      });
    });

    document.getElementById("adminKpis").innerHTML = `
      <div class="kpi-card">
        <span>Total Passengers Booked</span>
        <strong>${totalPassengers.toLocaleString("en-IN")}</strong>
        <small>Across ${totalRoutes} active drop-off waves</small>
      </div>
      <div class="kpi-card">
        <span>Buses Auto-Allocated</span>
        <strong>${totalBuses}</strong>
        <small>40-seat AC coaches @ live demand</small>
      </div>
      <div class="kpi-card">
        <span>Active User Bookings</span>
        <strong>${state.bookings.filter((b) => b.status === "Confirmed").length}</strong>
        <small>${state.bookings.filter((b) => b.checkedIn).length} riders checked in</small>
      </div>
      <div class="kpi-card">
        <span>Est. Crowd Savings</span>
        <strong class="emerald-text">${formatINR(estRiderSavings)}</strong>
        <small>Saved vs. post-concert surge cabs</small>
      </div>
    `;

    document.getElementById("adminRoutesBody").innerHTML = routeRows
      .map(
        ({ ev, rt, hub, stats }) => `
        <tr>
          <td><strong>${escapeHtml(ev.title)}</strong><div class="small muted">${formatDate(ev.date)}</div></td>
          <td>${escapeHtml(hub.name)}<div class="small muted">${formatINR(hub.baseFare)}</div></td>
          <td>${escapeHtml(rt.waveTime)}<div class="small muted">${escapeHtml(rt.waveLabel)}</div></td>
          <td><strong>${stats.booked}</strong> / ${stats.totalCapacity}</td>
          <td>
            <div class="util-bar">
              <div class="util-fill ${stats.booked < LOW_DEMAND_THRESHOLD ? "low" : stats.utilizationPct >= 80 ? "high" : ""}" style="width:${stats.utilizationPct}%"></div>
            </div>
            <span class="small muted">${stats.utilizationPct}%</span>
          </td>
          <td><strong>${stats.busesNeeded}</strong> ${stats.busesNeeded === 1 ? "bus" : "buses"}</td>
          <td><span class="tag tag-${stats.tone}">${escapeHtml(stats.status)}</span></td>
        </tr>`
      )
      .join("");

    renderManifest();
  }

  function renderManifest() {
    const q = document.getElementById("manifestSearchInput").value.trim().toLowerCase();
    const rows = state.bookings.filter(
      (b) =>
        !q ||
        b.bookingId.toLowerCase().includes(q) ||
        b.passengerName.toLowerCase().includes(q) ||
        b.hubName.toLowerCase().includes(q)
    );

    const tbody = document.getElementById("adminManifestBody");
    if (rows.length === 0) {
      tbody.innerHTML = `<tr><td colspan="7" class="muted" style="text-align:center; padding:24px;">No bookings match this search.</td></tr>`;
      return;
    }

    tbody.innerHTML = rows
      .map(
        (b) => `
        <tr>
          <td><code style="color:var(--amber)">${escapeHtml(b.bookingId)}</code></td>
          <td><strong>${escapeHtml(b.passengerName)}</strong><div class="small muted">${escapeHtml(b.phone)}</div></td>
          <td>${escapeHtml(b.eventTitle)}<div class="small muted">${escapeHtml(b.waveTime)}</div></td>
          <td>${escapeHtml(b.hubName)}</td>
          <td>${b.seats.join(", ")}</td>
          <td>${formatINR(b.grandTotal)}</td>
          <td>
            ${
              b.status === "Cancelled"
                ? `<span class="tag tag-danger">Cancelled</span>`
                : `<button class="btn btn-sm ${b.checkedIn ? "btn-emerald" : "btn-outline"}" type="button" data-toggle-checkin="${b.bookingId}">
                    ${b.checkedIn ? "✓ Boarded" : "Mark Boarded"}
                  </button>`
            }
          </td>
        </tr>`
      )
      .join("");
  }

  async function saveNewEvent() {
    const title = document.getElementById("newEvTitle").value.trim();
    const venue = document.getElementById("newEvVenue").value.trim();
    const gate = document.getElementById("newEvGate").value.trim();
    const date = document.getElementById("newEvDate").value;
    const endTime = document.getElementById("newEvEnd").value;
    const category = document.getElementById("newEvCategory").value;
    const surge = parseFloat(document.getElementById("newEvSurge").value) || 2.8;
    const selectedHubs = [...document.querySelectorAll("#newEvHubs input:checked")].map((i) => i.value);

    if (!title || !venue || !gate || !date) {
      showToast("Please fill all required event fields.", "error");
      return;
    }
    if (selectedHubs.length === 0) {
      showToast("Select at least one drop-off hub.", "error");
      return;
    }

    if (apiMode) {
      try {
        const resp = await apiRequest("/api/events", {
          method: "POST",
          body: JSON.stringify({
            title,
            venue,
            pickupGate: gate,
            date,
            endTime,
            category,
            expectedSurge: surge,
            hubIds: selectedHubs
          })
        });
        applyServerState(resp.state);
        closeModal("addEventModal");
        document.getElementById("addEventForm").reset();
        updateHeroStats();
        renderEvents();
        renderAdmin();
        showToast(`Added "${title}" with ${resp.event.routes.length} shuttle waves.`);
      } catch (err) {
        showToast(err.message, "error");
      }
      return;
    }

    const addMinutes = (hhmm, mins) => {
      const [h, m] = hhmm.split(":").map(Number);
      const total = (h * 60 + m + mins) % (24 * 60);
      return `${String(Math.floor(total / 60)).padStart(2, "0")}:${String(total % 60).padStart(2, "0")}`;
    };

    const gradients = [
      "linear-gradient(135deg, #431407 0%, #c2410c 55%, #f59e0b 100%)",
      "linear-gradient(135deg, #064e3b 0%, #0f766e 55%, #2dd4bf 100%)",
      "linear-gradient(135deg, #1e1b4b 0%, #6d28d9 55%, #a78bfa 100%)"
    ];

    const evId = "ev-" + Date.now();
    const routes = [];
    selectedHubs.forEach((hubId) => {
      routes.push({
        id: `${evId}-${hubId}-1`,
        hubId,
        waveTime: addMinutes(endTime, 15),
        waveLabel: "Wave 1 (+15 min)",
        bookedSeats: []
      });
      routes.push({
        id: `${evId}-${hubId}-2`,
        hubId,
        waveTime: addMinutes(endTime, 35),
        waveLabel: "Wave 2 (+35 min)",
        bookedSeats: []
      });
    });

    state.events.unshift({
      id: evId,
      title,
      artist: "Featured Live Lineup",
      category,
      venue,
      pickupGate: gate,
      date,
      endTime,
      expectedSurge: surge,
      gradient: gradients[state.events.length % gradients.length],
      ticketTiers: [
        { id: "ga", name: "General Pass", price: 999 },
        { id: "fan", name: "Fan Pit", price: 1999 },
        { id: "vip", name: "VIP Lounge", price: 3499 }
      ],
      routes
    });

    saveState();
    closeModal("addEventModal");
    document.getElementById("addEventForm").reset();
    updateHeroStats();
    renderEvents();
    renderAdmin();
    showToast(`Added "${title}" with ${routes.length} shuttle waves.`);
  }

  // ---------- Event Wiring ----------
  function bindEvents() {
    // Navigation
    document.querySelectorAll("[data-view]").forEach((btn) =>
      btn.addEventListener("click", () => switchView(btn.dataset.view))
    );
    document.querySelectorAll("[data-view-jump]").forEach((btn) =>
      btn.addEventListener("click", () => switchView(btn.dataset.viewJump))
    );
    document.querySelector("[data-nav='concerts']").addEventListener("click", (e) => {
      e.preventDefault();
      switchView("concerts");
    });

    // Modals close
    document.querySelectorAll("[data-close-modal]").forEach((btn) =>
      btn.addEventListener("click", () => closeModal(btn.dataset.closeModal))
    );
    document.querySelectorAll(".modal-backdrop").forEach((backdrop) =>
      backdrop.addEventListener("click", (e) => {
        if (e.target === backdrop) backdrop.hidden = true;
      })
    );
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        document.querySelectorAll(".modal-backdrop").forEach((m) => (m.hidden = true));
      }
    });

    document.getElementById("howItWorksBtn").addEventListener("click", () => openModal("howModal"));

    // Event filters
    document.getElementById("searchInput").addEventListener("input", renderEvents);
    document.getElementById("hubFilter").addEventListener("change", renderEvents);
    document.getElementById("categoryFilter").addEventListener("change", renderEvents);
    document.getElementById("clearFiltersBtn").addEventListener("click", () => {
      document.getElementById("searchInput").value = "";
      document.getElementById("hubFilter").value = "all";
      document.getElementById("categoryFilter").value = "all";
      renderEvents();
    });

    // Delegated clicks for concert cards
    document.getElementById("eventGrid").addEventListener("click", (e) => {
      const btn = e.target.closest("[data-book-event]");
      if (btn) openBookingModal(btn.dataset.bookEvent);
    });

    // Calculator
    ["calcHub", "calcSurge", "calcPassengers", "calcAuto"].forEach((id) =>
      document.getElementById(id).addEventListener("input", updateCalculator)
    );
    document.getElementById("calcBookNowBtn").addEventListener("click", () => {
      const hubId = document.getElementById("calcHub").value;
      const matchingEvent = state.events.find((ev) => ev.routes.some((r) => r.hubId === hubId)) || state.events[0];
      if (matchingEvent) openBookingModal(matchingEvent.id, hubId);
    });

    // Booking modal interactions
    document.getElementById("bundleConcertToggle").addEventListener("change", (e) => {
      bookingDraft.bundleConcert = e.target.checked;
      renderBookingStep1();
    });

    document.getElementById("concertTierGrid").addEventListener("click", (e) => {
      const btn = e.target.closest("[data-select-tier]");
      if (!btn) return;
      bookingDraft.tierId = btn.dataset.selectTier;
      renderBookingStep1();
    });

    document.getElementById("bookingHubGrid").addEventListener("click", (e) => {
      const btn = e.target.closest("[data-select-hub]");
      if (!btn) return;
      bookingDraft.hubId = btn.dataset.selectHub;
      bookingDraft.selectedSeats = [];
      const ev = getEvent(bookingDraft.eventId);
      const routes = ev.routes.filter((r) => r.hubId === bookingDraft.hubId);
      const open = routes.find((r) => BusAllocator.calculate(r).availableOnCurrentBus > 0) || routes[0];
      bookingDraft.routeId = open?.id || null;
      renderBookingStep1();
    });

    document.getElementById("bookingWaveGrid").addEventListener("click", (e) => {
      const btn = e.target.closest("[data-select-wave]");
      if (!btn || btn.disabled) return;
      bookingDraft.routeId = btn.dataset.selectWave;
      bookingDraft.selectedSeats = [];
      renderBookingStep1();
    });

    document.getElementById("seatMap").addEventListener("click", (e) => {
      const btn = e.target.closest("[data-seat]");
      if (!btn || btn.disabled) return;
      const seat = parseInt(btn.dataset.seat, 10);
      const idx = bookingDraft.selectedSeats.indexOf(seat);
      if (idx >= 0) {
        bookingDraft.selectedSeats.splice(idx, 1);
      } else {
        if (bookingDraft.selectedSeats.length >= MAX_SEATS_PER_BOOKING) {
          showToast(`Maximum ${MAX_SEATS_PER_BOOKING} seats per booking.`, "info");
          return;
        }
        bookingDraft.selectedSeats.push(seat);
      }
      renderSeatMap();
    });

    document.querySelectorAll('input[name="payMethod"]').forEach((radio) =>
      radio.addEventListener("change", () => {
        document.querySelectorAll(".pay-pill").forEach((p) => p.classList.remove("active"));
        radio.closest(".pay-pill").classList.add("active");
      })
    );

    document.getElementById("bookingBackBtn").addEventListener("click", () => {
      if (bookingDraft.step > 1) setBookingStep(bookingDraft.step - 1);
    });

    document.getElementById("bookingNextBtn").addEventListener("click", () => {
      if (bookingDraft.step === 1) {
        if (!bookingDraft.routeId) {
          showToast("Please pick an available departure wave.", "error");
          return;
        }
        setBookingStep(2);
      } else if (bookingDraft.step === 2) {
        if (bookingDraft.selectedSeats.length === 0) {
          showToast("Please select at least 1 bus seat to continue.", "error");
          return;
        }
        setBookingStep(3);
      } else {
        finalizeBooking();
      }
    });

    // Tickets view
    document.getElementById("ticketSearchInput").addEventListener("input", renderTickets);
    document.getElementById("ticketsList").addEventListener("click", (e) => {
      const viewBtn = e.target.closest("[data-view-pass]");
      if (viewBtn) {
        const b = state.bookings.find((x) => x.bookingId === viewBtn.dataset.viewPass);
        if (b) openPassModal(b);
      }
      const cancelBtn = e.target.closest("[data-cancel-booking]");
      if (cancelBtn) cancelBooking(cancelBtn.dataset.cancelBooking);
    });

    // Pass modal actions
    document.getElementById("printPassBtn").addEventListener("click", () => window.print());
    document.getElementById("downloadPassBtn").addEventListener("click", () => {
      if (activePassBooking) downloadPassText(activePassBooking);
    });

    // Admin view
    document.getElementById("adminEventFilter").addEventListener("change", renderAdmin);
    document.getElementById("manifestSearchInput").addEventListener("input", renderManifest);
    document.getElementById("adminManifestBody").addEventListener("click", async (e) => {
      const btn = e.target.closest("[data-toggle-checkin]");
      if (!btn) return;
      const bookingId = btn.dataset.toggleCheckin;
      let checkedIn;
      if (apiMode) {
        try {
          const resp = await apiRequest(`/api/bookings/${encodeURIComponent(bookingId)}/checkin`, { method: "POST" });
          applyServerState(resp.state);
          checkedIn = resp.booking.checkedIn;
        } catch (err) {
          showToast(err.message, "error");
          return;
        }
      } else {
        const b = state.bookings.find((x) => x.bookingId === bookingId);
        if (!b) return;
        b.checkedIn = !b.checkedIn;
        checkedIn = b.checkedIn;
        saveState();
      }
      renderAdmin();
      showToast(`${bookingId} marked as ${checkedIn ? "Boarded" : "Pending"}.`, "info");
    });

    document.getElementById("openAddEventBtn").addEventListener("click", () => {
      document.getElementById("newEvDate").value = getFutureDate(7);
      openModal("addEventModal");
    });
    document.getElementById("saveNewEventBtn").addEventListener("click", saveNewEvent);

    document.getElementById("resetDemoBtn").addEventListener("click", async () => {
      if (!confirm("Reset all concerts and bookings back to default demo data?")) return;
      if (apiMode) {
        try {
          const resp = await apiRequest("/api/reset", { method: "POST" });
          applyServerState(resp.state);
        } catch (err) {
          showToast(err.message, "error");
          return;
        }
      } else {
        state = buildSeedState();
        saveState();
      }
      updateHeroStats();
      renderEvents();
      renderTickets();
      renderAdmin();
      showToast("Demo data reset to defaults.", "info");
    });
  }

  // ---------- Init ----------
  async function init() {
    if (window.location.protocol.startsWith("http")) {
      try {
        const serverState = await apiRequest("/api/state");
        if (serverState && Array.isArray(serverState.events)) {
          apiMode = true;
          applyServerState(serverState);
        }
      } catch {
        apiMode = false;
      }
    }

    updateBackendBadge();
    populateHubDropdowns();
    updateHeroStats();
    renderEvents();
    renderHubNetwork();
    updateCalculator();
    bindEvents();
  }

  init();
})();
