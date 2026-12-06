"use strict";

(() => {
  const D = window.Ducky;
  const API = window.DuckyAPI;
  const ready = Promise.resolve(D.readyPromise || D.ready);
  const state = { page: null, date: null, days: [], schedule: null, selection: null, wallet: null, loading: false, request: 0, busy: false, daypart: "all" };
  const now = () => Number(D.now ? D.now() : Date.now());
  const escape = (value) => D.escape(String(value ?? ""));
  const today = () => {
    const parts = new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh", year: "numeric", month: "2-digit", day: "2-digit" }).formatToParts(new Date(now()));
    return ["year", "month", "day"].map((key) => parts.find((part) => part.type === key).value).join("-");
  };
  const plusDays = (date, amount) => {
    const value = new Date(`${date}T12:00:00Z`);
    value.setUTCDate(value.getUTCDate() + amount);
    return value.toISOString().slice(0, 10);
  };
  const hours = () => Array.from({ length: D.config.closeHour - D.config.openHour }, (_, index) => index + D.config.openHour);
  const slot = (courtId, hour) => state.schedule?.slots?.find((item) => String(item.courtId) === String(courtId) && Number(item.startHour) === hour);
  const hasTimeToHold = (hour) => Date.parse(`${state.date}T${String(hour).padStart(2, "0")}:00:00+07:00`) - now() >= (D.config.holdSeconds || 300) * 1000;
  const isFree = (courtId, hour) => state.schedule && slot(courtId, hour)?.status === "FREE" && hasTimeToHold(hour);
  const maxDuration = (courtId, startHour) => {
    let duration = 0;
    while (startHour + duration < D.config.closeHour && isFree(courtId, startHour + duration)) duration += 1;
    return duration;
  };
  const findCourt = (courtId) => state.schedule?.courts?.find((court) => String(court.id) === String(courtId));
  const dayPartIncludes = (hour) => state.daypart === "all" || (state.daypart === "morning" && hour < 12) || (state.daypart === "afternoon" && hour >= 12 && hour < 17) || (state.daypart === "evening" && hour >= 17);

  function drawDates() {
    const focusedDate = document.activeElement?.closest?.('[data-action="schedule-date"]')?.dataset.date;
    const month = new Intl.DateTimeFormat("vi-VN", { month: "long", year: "numeric", timeZone: "UTC" }).format(new Date(`${state.date}T12:00:00Z`));
    document.querySelector("#schedule-month").textContent = month.charAt(0).toUpperCase() + month.slice(1);
    document.querySelector("#schedule-days").innerHTML = state.days.map((date, index) => {
      const week = ["CN", "T2", "T3", "T4", "T5", "T6", "T7"][new Date(`${date}T12:00:00Z`).getUTCDay()];
      const note = index === 0 ? "Hôm nay" : index === 1 ? "Ngày mai" : "";
      return `<button class="schedule-day${date === state.date ? " is-active" : ""}" type="button" data-action="schedule-date" data-date="${date}" aria-pressed="${date === state.date}" aria-label="${escape(D.date(date))}"><span class="schedule-day-week">${week}</span><strong class="schedule-day-number">${date.slice(-2)}</strong><span class="schedule-day-note">${note}</span></button>`;
    }).join("");
    if (focusedDate) {
      const replacement = [...document.querySelectorAll('[data-action="schedule-date"]')].find(button => button.dataset.date === focusedDate);
      replacement?.focus({ preventScroll: true });
    }
    const selectedIndex = state.days.indexOf(state.date);
    state.page.querySelector('[data-action="schedule-step"][data-step="-1"]').disabled = selectedIndex <= 0;
    state.page.querySelector('[data-action="schedule-step"][data-step="1"]').disabled = selectedIndex >= 7;
  }

  function drawGrid() {
    const active = document.activeElement;
    const focusedSlot = active?.dataset?.action === "schedule-slot"
      ? { courtId: active.dataset.courtId, hour: active.dataset.hour } : null;
    const head = document.querySelector("#schedule-head");
    const body = document.querySelector("#schedule-body");
    const courts = state.schedule?.courts || [];
    if (!courts.length) {
      head.innerHTML = "";
      body.innerHTML = '<tr><td class="schedule-loading">Chưa có sân được cấu hình. Vui lòng quay lại sau.</td></tr>';
      return;
    }
    head.innerHTML = `<tr><th scope="col">Giờ chơi</th>${courts.map((court) => `<th scope="col"><span class="schedule-court-code">${escape(court.code)}</span>${escape(court.name)}</th>`).join("")}</tr>`;
    body.innerHTML = hours().filter(dayPartIncludes).map((hour) => {
      const cells = courts.map((court) => {
        const current = slot(court.id, hour);
        const selected = state.selection && String(state.selection.courtId) === String(court.id) && hour >= state.selection.startHour && hour < state.selection.startHour + state.selection.duration;
        let label = "Chưa có dữ liệu";
        let className = "is-unknown";
        let disabled = true;
        if (current?.status === "FREE") {
          disabled = !hasTimeToHold(hour);
          label = disabled ? "Đã đóng" : selected ? "✓ Đã chọn" : "Trống";
          className = disabled ? "is-past" : selected ? "is-selected" : "is-free";
        } else if (current?.status === "PENDING") {
          label = current.isOwn ? "◷ Bạn đang giữ" : "◷ Đang giữ chỗ";
          className = current.isOwn ? "is-own" : "is-pending";
        } else if (current?.status === "PAID") {
          label = current.isOwn ? "Lịch của bạn" : "Đã đặt";
          className = current.isOwn ? "is-own" : "is-paid";
        }
        if (current?.isOwn && current.bookingId) disabled = false;
        return `<td><button type="button" class="schedule-slot ${className}" data-action="schedule-slot" data-court-id="${escape(court.id)}" data-hour="${hour}" aria-label="${escape(court.name)}, ${D.hour(hour)} đến ${D.hour(hour + 1)}, ${escape(label.replace(/[✓◷♧]/g, "").trim())}" aria-pressed="${Boolean(selected)}"${disabled ? " disabled" : ""}>${label}</button></td>`;
      }).join("");
      return `<tr><th scope="row">${D.hour(hour)}</th>${cells}</tr>`;
    }).join("");
    if (focusedSlot) {
      const replacement = [...body.querySelectorAll('[data-action="schedule-slot"]')].find(button =>
        button.dataset.courtId === focusedSlot.courtId && button.dataset.hour === focusedSlot.hour);
      if (replacement && !replacement.disabled) replacement.focus({ preventScroll: true });
      else document.querySelector(".schedule-scroll")?.focus({ preventScroll: true });
    }
  }

  function drawSelection() {
    const selection = state.selection;
    const form = document.querySelector("#booking-selection-form");
    const empty = document.querySelector("#booking-selection-empty");
    const court = selection && findCourt(selection.courtId);
    form.hidden = !court;
    empty.hidden = Boolean(court);
    const user = D.session;
    document.querySelector("#booking-wallet-available").textContent = state.wallet ? D.money(state.wallet.available) : "—";
    const topup = state.page.querySelector('[data-action="booking-topup"]');
    topup.innerHTML = user ? 'Nạp thêm vào ví <span aria-hidden="true">↗</span>' : 'Đăng nhập để xem ví <span aria-hidden="true">↗</span>';
    if (!court) return;
    document.querySelector("#selected-court-name").textContent = court.name;
    document.querySelector("#selected-court-date").textContent = D.date(state.date);
    document.querySelector("#booking-full-name").value = user?.fullName || "Đăng nhập để đặt sân";
    document.querySelector("#booking-start-hour").innerHTML = hours().map((hour) => `<option value="${hour}"${hour === selection.startHour ? " selected" : ""}${!isFree(court.id, hour) ? " disabled" : ""}>${D.hour(hour)}</option>`).join("");
    const maximum = maxDuration(court.id, selection.startHour);
    selection.duration = Math.max(1, Math.min(selection.duration, maximum));
    document.querySelector("#booking-duration").innerHTML = Array.from({ length: maximum }, (_, index) => index + 1).map((duration) => `<option value="${duration}"${duration === selection.duration ? " selected" : ""}>${duration} giờ</option>`).join("");
    document.querySelector("#booking-time-range").textContent = `${D.hour(selection.startHour)} – ${D.hour(selection.startHour + selection.duration)}`;
    const price = Number(D.config.hourlyPrice);
    const configured = Number.isSafeInteger(price) && price > 0;
    document.querySelector("#booking-unit-price").textContent = configured ? D.money(price) : "Chưa cấu hình";
    document.querySelector("#booking-total").textContent = configured ? D.money(price * selection.duration) : "—";
    const submit = document.querySelector("#booking-hold-button");
    submit.disabled = state.busy || !configured || !maximum || state.loading;
    submit.innerHTML = state.busy ? "Đang giữ sân…" : user ? 'Giữ sân trong 5 phút <span aria-hidden="true">→</span>' : 'Đăng nhập để đặt sân <span aria-hidden="true">→</span>';
  }

  async function loadWallet() {
    state.wallet = null;
    if (!D.session) {
      drawSelection();
      return;
    }
    try {
      state.wallet = await API.getWallet();
    } catch {
      // Unknown wallet data must not be represented as a zero balance.
      state.wallet = null;
    }
    drawSelection();
  }

  async function loadSchedule({ preserveSelection = true } = {}) {
    if (!state.page) return;
    const request = ++state.request;
    state.loading = true;
    if (!preserveSelection) state.selection = null;
    drawDates();
    drawSelection();
    document.querySelector("#schedule-body").setAttribute("aria-busy", "true");
    if (!state.schedule) document.querySelector("#schedule-body").innerHTML = '<tr><td class="schedule-loading">Đang tải lịch sân…</td></tr>';
    try {
      const result = await API.getSchedule(state.date);
      if (request !== state.request) return;
      if (!result || !Array.isArray(result.courts) || !Array.isArray(result.slots)) throw new Error("Dữ liệu lịch sân chưa hợp lệ.");
      state.schedule = result;
      if (state.selection) {
        const maximum = maxDuration(state.selection.courtId, state.selection.startHour);
        if (!maximum) state.selection = null;
        else state.selection.duration = Math.min(state.selection.duration, maximum);
      }
      state.loading = false;
      drawGrid();
      drawSelection();
    } catch (error) {
      if (request !== state.request) return;
      state.schedule = null;
      state.selection = null;
      state.loading = false;
      document.querySelector("#schedule-head").innerHTML = "";
      document.querySelector("#schedule-body").innerHTML = `<tr><td class="schedule-loading"><div class="error-note">${escape(error.message || "Không thể tải lịch sân. Vui lòng thử lại.")}</div><button class="btn btn-ghost btn-small" type="button" data-action="schedule-retry">Tải lại lịch sân</button></td></tr>`;
      drawSelection();
    } finally {
      if (request === state.request) document.querySelector("#schedule-body").setAttribute("aria-busy", "false");
    }
  }

  async function setDate(date) {
    if (!state.days.includes(date)) return;
    state.date = date;
    state.schedule = null;
    state.selection = null;
    D.formError(document.querySelector("#booking-selection-form"), "");
    await loadSchedule({ preserveSelection: false });
  }

  function selectSlot(courtId, hour, duration = null) {
    if (!isFree(courtId, hour) || state.loading) return false;
    const previous = state.selection;
    if (duration !== null) {
      state.selection = { courtId, startHour: hour, duration: Math.max(1, Math.min(Number(duration) || 1, maxDuration(courtId, hour))) };
    } else if (previous && String(previous.courtId) === String(courtId) && hour > previous.startHour && hour < previous.startHour + maxDuration(courtId, previous.startHour)) {
      previous.duration = hour - previous.startHour + 1;
    } else {
      state.selection = { courtId, startHour: hour, duration: 1 };
    }
    D.formError(document.querySelector("#booking-selection-form"), "");
    drawSelection();
    drawGrid();
    return true;
  }

  async function hold(event) {
    event.preventDefault();
    if (state.busy || !state.selection) return;
    const selection = { ...state.selection };
    if (!D.session) {
      D.navigate("login", { next: "schedule", date: state.date, courtId: selection.courtId, startHour: selection.startHour, duration: selection.duration });
      return;
    }
    const form = event.currentTarget;
    D.formError(form, "");
    state.busy = true;
    drawSelection();
    try {
      const fingerprint=JSON.stringify([selection.courtId,state.date,selection.startHour,selection.duration]);
      if(state.holdFingerprint!==fingerprint){state.holdKey=API.requestKey();state.holdFingerprint=fingerprint;}
      const booking = await API.holdBooking({ courtId: selection.courtId, playDate: state.date, startHour: selection.startHour, duration: selection.duration,requestKey:state.holdKey });
      state.holdFingerprint=null;state.holdKey=null;
      state.selection = null;
      await loadSchedule({ preserveSelection: false });
      D.notify("Đã giữ sân. Bạn có 5 phút để thanh toán.");
      await window.DuckyBooking.openPayment(booking.id);
    } catch (error) {
      const message = error.message || "Không thể giữ sân. Lịch có thể đã thay đổi, vui lòng chọn lại.";
      D.notify(message, "error");
      D.formError(form, message);
      await loadSchedule();
    } finally {
      state.busy = false;
      drawSelection();
    }
  }

  window.DuckySchedule = {
    async select({ date, courtId, startHour, duration = 1 }) {
      await ready;
      if (!state.page) return false;
      if (date && state.days.includes(date) && date !== state.date) await setDate(date);
      if (state.loading) return false;
      return selectSlot(courtId, Number(startHour), duration);
    },
    refresh: () => loadSchedule()
  };

  async function init() {
    await ready;
    state.page = document.querySelector('[data-page="schedule"]');
    if (!state.page) return;
    state.days = Array.from({ length: 8 }, (_, index) => plusDays(today(), index));
    const params = new URLSearchParams(location.search);
    state.date = state.days.includes(params.get("date")) ? params.get("date") : state.days[0];
    const price = Number(D.config.hourlyPrice);
    document.querySelector("#schedule-meta").textContent = `${D.hour(D.config.openHour)} – ${D.hour(D.config.closeHour)}${price > 0 ? `  |  ${D.money(price)} / giờ` : ""}`;
    state.page.querySelector("[data-demo-only]").hidden = API.mode !== "demo";
    state.page.addEventListener("click", (event) => {
      const button = event.target.closest("[data-action]");
      if (!button) return;
      switch (button.dataset.action) {
        case "schedule-date": setDate(button.dataset.date); break;
        case "schedule-step": {
          const index = state.days.indexOf(state.date) + Number(button.dataset.step);
          if (state.days[index]) setDate(state.days[index]);
          break;
        }
        case "schedule-today": setDate(state.days[0]); break;
        case "schedule-retry": loadSchedule(); break;
        case "schedule-slot": {
          const current = slot(button.dataset.courtId, Number(button.dataset.hour));
          if (current?.isOwn && current.bookingId) {
            if (current.status === "PAID") window.DuckyTicket.open(current.bookingId);
            else if (current.status === "PENDING") window.DuckyBooking.openPayment(current.bookingId);
          } else selectSlot(button.dataset.courtId, Number(button.dataset.hour));
          break;
        }
        case "booking-topup":
          if (D.session) window.DuckyWallet.openTopup();
          else D.navigate("login", { next: "schedule", date: state.date });
          break;
      }
    });
    document.querySelector("#schedule-daypart").addEventListener("change", (event) => {
      state.daypart = event.target.value;
      if (state.schedule) drawGrid();
    });
    document.querySelector("#booking-start-hour").addEventListener("change", (event) => {
      if (state.selection) selectSlot(state.selection.courtId, Number(event.target.value), state.selection.duration);
    });
    document.querySelector("#booking-duration").addEventListener("change", (event) => {
      if (state.selection) selectSlot(state.selection.courtId, state.selection.startHour, Number(event.target.value));
    });
    document.querySelector("#booking-selection-form").addEventListener("submit", hold);
    document.addEventListener("ducky:data-changed", () => {
      if (!state.loading && !state.busy) loadSchedule();
      loadWallet();
    });
    document.addEventListener("ducky:session-changed", () => {
      loadWallet();
      drawSelection();
    });
    await Promise.all([loadSchedule(), loadWallet()]);
    const courtId = params.get("courtId");
    const startHour = Number(params.get("startHour"));
    if (courtId && params.has("startHour")) selectSlot(courtId, startHour, Number(params.get("duration")) || 1);
    const refreshTimer = setInterval(() => {
      if (!document.hidden && !state.loading && !state.busy) loadSchedule();
    }, 10000);
    // Native navigation disposes timers; BFCache freezes and resumes them without clearing.
  }

  init().catch((error) => console.error("Schedule UI could not initialize:", error));
})();
