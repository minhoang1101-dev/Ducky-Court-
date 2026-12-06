"use strict";

(() => {
  const D = window.Ducky;
  const API = window.DuckyAPI;
  const ready = Promise.resolve(D.readyPromise || D.ready);
  const state = { preferredBookingId: new URLSearchParams(location.search).get("bookingId"), page: null, bookings: [], filter: "ALL", search: "", pendingId: null, loading: false, request: 0, expiryReload: null, error: null };
  const escape = (value) => D.escape(String(value ?? ""));
  const now = () => Number(D.now ? D.now() : Date.now());
  const remaining = (booking) => Math.max(0, Math.ceil((Date.parse(booking.expiresAt) - now()) / 1000));
  const time = (seconds) => `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}`;
  const normalize = (value) => String(value ?? "").normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/đ/g, "d").replace(/Đ/g, "D").toLowerCase();
  const statusOf = (booking) => booking.status === "PENDING" && remaining(booking) === 0 ? "CANCELLED" : booking.status;

  function courtIllustration(booking) {
    const cancelled = statusOf(booking) === "CANCELLED";
    const code = String(booking.courtName || "").match(/\d+/)?.[0] || "";
    return `<div class="history-court-thumb${cancelled ? " is-cancelled" : ""}" aria-hidden="true"><svg viewBox="0 0 70 95" fill="none"><g stroke="currentColor" stroke-width=".8"><path d="M10 3h50v89H10zM10 47.5h50M15 3v89M55 3v89M10 16h50M10 79h50M35 3v13M35 79v13M15 34h40M15 61h40"/></g></svg><span>${escape(code)}</span></div>`;
  }

  function emptyMarkup(title, message, { login = false, retry = false, clear = false } = {}) {
    const actions = retry
      ? '<button class="btn btn-primary" type="button" data-action="history-retry">Thử tải lại <span aria-hidden="true">→</span></button>'
      : login
        ? '<button class="btn btn-primary" type="button" data-action="history-login">Đăng nhập <span aria-hidden="true">→</span></button>'
        : `${clear ? '<button class="btn btn-ghost" type="button" data-action="history-clear">Xóa bộ lọc</button>' : ""}<button class="btn btn-primary" type="button" data-action="history-new">Tìm sân trống <span aria-hidden="true">→</span></button>`;
    return `<div class="history-empty"><div class="history-empty-icon" aria-hidden="true">▤</div><h2>${escape(title)}</h2><p>${escape(message)}</p><div class="history-empty-actions">${actions}</div></div>`;
  }

  function bookingCard(booking) {
    const status = statusOf(booking);
    const statuses = { PAID: ["Đã đặt", "paid"], PENDING: ["Đang xử lí", "pending"], CANCELLED: ["Đã hủy", "cancelled"] };
    const [label, className] = statuses[status] || ["Chưa xác định", "cancelled"];
    const id = escape(booking.id);
    const action = status === "PAID"
      ? `<button class="btn btn-ghost btn-small" type="button" data-action="history-ticket" data-booking-id="${id}">▦ Xem vé QR</button>`
      : status === "PENDING"
        ? `<button class="btn btn-primary btn-small" type="button" data-action="history-pay" data-booking-id="${id}">Thanh toán <span aria-hidden="true">→</span></button>`
        : '<button class="btn btn-ghost btn-small" type="button" data-action="history-new">Đặt sân mới <span aria-hidden="true">↗</span></button>';
    const note = status === "PENDING"
      ? `<p class="history-booking-note">Còn <strong data-booking-expires="${escape(booking.expiresAt)}" data-booking-id="${id}">${time(remaining(booking))}</strong> để thanh toán</p>`
      : status === "CANCELLED" ? '<p class="history-booking-note is-cancelled">Đã hết thời gian thanh toán 5 phút.</p>' : "";
    return `<article class="history-booking-card" aria-label="${escape(booking.courtName)}, ${escape(booking.publicId)}, ${label}">
      ${courtIllustration(booking)}
      <div class="history-booking-content">
        <p class="history-booking-code">${escape(booking.publicId)}</p>
        <div class="history-booking-title"><h2>${escape(booking.courtName)}</h2><span class="pill pill-${className}">• ${label}</span></div>
        <p class="history-booking-meta"><span>▤ ${escape(D.date(booking.playDate))}</span><span>◷ ${D.hour(booking.startHour)} – ${D.hour(Number(booking.startHour) + Number(booking.duration))} · ${Number(booking.duration)} giờ</span></p>
        ${note}
      </div>
      <div class="history-booking-action"><strong>${escape(D.money(booking.total))}</strong>${action}</div>
    </article>`;
  }

  function drawSummary() {
    const counts = { ALL: state.bookings.length, PAID: 0, PENDING: 0, CANCELLED: 0 };
    let paidHours = 0;
    state.bookings.forEach((booking) => {
      const status = statusOf(booking);
      if (status in counts) counts[status] += 1;
      if (status === "PAID") paidHours += Number(booking.duration);
    });
    state.page.querySelectorAll("[data-history-count]").forEach((element) => { element.textContent = counts[element.dataset.historyCount]; });
    document.querySelector("#history-paid-count").textContent = D.session ? counts.PAID : "—";
    document.querySelector("#history-hours-count").textContent = D.session ? paidHours : "—";
    state.page.querySelectorAll("[data-history-filter]").forEach((button) => {
      const selected = button.dataset.historyFilter === state.filter;
      button.classList.toggle("is-active", selected);
      button.setAttribute("aria-pressed", String(selected));
    });
    const candidates = state.bookings.filter((booking) => statusOf(booking) === "PENDING").sort((a, b) => Date.parse(a.expiresAt) - Date.parse(b.expiresAt));
    const pending = candidates.find((booking) => String(booking.id) === state.preferredBookingId) || candidates[0];
    const reminder = document.querySelector("#history-pending-reminder");
    reminder.hidden = !pending;
    state.pendingId = pending?.id || null;
    if (pending) {
      document.querySelector("#history-pending-text").textContent = `Bạn đang giữ ${pending.courtName}`;
      document.querySelector("#history-pending-countdown").textContent = time(remaining(pending));
    }
  }

  function draw() {
    if (!state.page) return;
    drawSummary();
    const list = document.querySelector("#history-list");
    list.setAttribute("aria-busy", "false");
    if (!D.session) {
      list.innerHTML = emptyMarkup("Những cuộc hẹn đang chờ bạn.", "Đăng nhập để xem lịch sử đặt sân và vé QR của bạn.", { login: true });
      return;
    }
    if (state.error) {
      state.page.querySelectorAll("[data-history-count]").forEach((element) => { element.textContent = "—"; });
      document.querySelector("#history-paid-count").textContent = "—";
      document.querySelector("#history-hours-count").textContent = "—";
      document.querySelector("#history-pending-reminder").hidden = true;
      list.innerHTML = emptyMarkup("Chưa tải được lịch sử đặt sân.", state.error, { retry: true });
      return;
    }
    if (!state.bookings.length) {
      list.innerHTML = emptyMarkup("Chưa có lượt đặt sân ở đây.", "Một trận cầu mới đang chờ bạn. Chọn giờ yêu thích để bắt đầu.");
      return;
    }
    const search = normalize(state.search.trim());
    const visible = state.bookings.filter((booking) => (state.filter === "ALL" || statusOf(booking) === state.filter) && (!search || normalize(`${booking.publicId} ${booking.courtName}`).includes(search)));
    if (!visible.length) {
      list.innerHTML = emptyMarkup("Chưa có lượt đặt sân ở đây.", search ? "Thử một mã đặt sân hoặc tên sân khác." : "Chưa có lượt đặt phù hợp với bộ lọc này.", { clear: true });
      return;
    }
    list.innerHTML = visible.map(bookingCard).join("");
  }

  async function load() {
    if (!state.page) return;
    const request = ++state.request;
    if (!D.session) {
      state.bookings = [];
      state.error = null;
      state.loading = false;
      draw();
      return;
    }
    state.loading = true;
    document.querySelector("#history-list").setAttribute("aria-busy", "true");
    try {
      const bookings = await API.getBookings();
      if (request !== state.request) return;
      if (!Array.isArray(bookings)) throw new Error("Lịch sử đặt sân chưa có dữ liệu hợp lệ.");
      state.bookings = [...bookings].sort((a, b) => Date.parse(b.createdAt) - Date.parse(a.createdAt));
      state.error = null;
      state.loading = false;
      draw();
    } catch (error) {
      if (request !== state.request) return;
      state.loading = false;
      state.error = error.message || "Kiểm tra kết nối rồi thử tải lại.";
      state.page.querySelectorAll("[data-history-count]").forEach((element) => { element.textContent = "—"; });
      document.querySelector("#history-list").setAttribute("aria-busy", "false");
      document.querySelector("#history-pending-reminder").hidden = true;
      document.querySelector("#history-paid-count").textContent = "—";
      document.querySelector("#history-hours-count").textContent = "—";
      document.querySelector("#history-list").innerHTML = emptyMarkup("Chưa tải được lịch sử đặt sân.", error.message || "Kiểm tra kết nối rồi thử tải lại.", { retry: true });
    }
  }

  function tick() {
    if (state.loading || state.error || !D.session) return;
    state.page.querySelectorAll("[data-booking-expires]").forEach((element) => {
      const seconds = Math.max(0, Math.ceil((Date.parse(element.dataset.bookingExpires) - now()) / 1000));
      element.textContent = time(seconds);
    });
    const pending = state.bookings.find((booking) => String(booking.id) === String(state.pendingId));
    if (pending) document.querySelector("#history-pending-countdown").textContent = time(remaining(pending));
    const expired = state.bookings.find((booking) => booking.status === "PENDING" && remaining(booking) === 0);
    if (expired && state.expiryReload !== expired.id) {
      state.expiryReload = expired.id;
      draw();
      load();
    }
  }

  window.DuckyHistory = {
    setFilter(status = "ALL", search = "") {
      if (!["ALL", "PAID", "PENDING", "CANCELLED"].includes(status)) return;
      state.filter = status;
      state.search = search;
      if (state.page) {
        document.querySelector("#history-search").value = search;
        draw();
      }
    },
    refresh: load
  };

  async function init() {
    await ready;
    state.page = document.querySelector('[data-page="history"]');
    if (!state.page) return;
    const params = new URLSearchParams(location.search);
    const filter = params.get("status");
    if (["PAID", "PENDING", "CANCELLED"].includes(filter)) state.filter = filter;
    state.search = params.get("q") || "";
    document.querySelector("#history-search").value = state.search;
    state.page.addEventListener("click", (event) => {
      const filterButton = event.target.closest("[data-history-filter]");
      if (filterButton) {
        state.filter = filterButton.dataset.historyFilter;
        draw();
        return;
      }
      const button = event.target.closest("[data-action]");
      switch (button?.dataset.action) {
        case "history-pay": window.DuckyBooking.openPayment(button.dataset.bookingId); break;
        case "history-ticket": window.DuckyTicket.open(button.dataset.bookingId); break;
        case "history-continue": if (state.pendingId) window.DuckyBooking.openPayment(state.pendingId); break;
        case "history-new": D.navigate("schedule"); break;
        case "history-login": D.navigate("login", { next: "history" }); break;
        case "history-retry": load(); break;
        case "history-clear": window.DuckyHistory.setFilter(); break;
      }
    });
    document.querySelector("#history-search").addEventListener("input", (event) => {
      state.search = event.target.value;
      draw();
    });
    document.addEventListener("ducky:data-changed", () => { if (!state.loading) load(); });
    document.addEventListener("ducky:session-changed", load);
    await load();
    const timer = setInterval(tick, 1000);
    // Native navigation disposes timers; BFCache freezes and resumes them without clearing.
  }

  init().catch((error) => console.error("History UI could not initialize:", error));
})();
