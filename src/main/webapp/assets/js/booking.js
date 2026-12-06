"use strict";

(() => {
  const D = window.Ducky;
  const API = window.DuckyAPI;
  const ready = Promise.resolve(D.readyPromise || D.ready);
  const state = { id: null, booking: null, wallet: null, busy: false, request: 0, timer: null, expiredRefresh: false };
  const escape = (value) => D.escape(String(value ?? ""));
  const now = () => Number(D.now ? D.now() : Date.now());
  const remaining = (booking) => Math.max(0, Math.ceil((Date.parse(booking.expiresAt) - now()) / 1000));
  const formatTime = (seconds) => `${String(Math.floor(seconds / 60)).padStart(2, "0")}:${String(seconds % 60).padStart(2, "0")}`;
  const dialog = () => document.querySelector("#payment-dialog");
  const body = () => document.querySelector("#payment-body");

  function close() {
    clearInterval(state.timer);
    state.timer = null;
    state.request += 1;
    D.closeModal("payment-dialog");
  }

  function renderError(message) {
    body().innerHTML = `<div class="error-note" role="alert">${escape(message)}</div><div class="payment-actions"><button class="btn btn-primary btn-block" type="button" data-action="payment-retry">Thử lại</button><button class="payment-later" type="button" data-action="payment-history">Đến lịch sử đặt sân</button></div>`;
  }

  function renderExpired() {
    clearInterval(state.timer);
    state.timer = null;
    document.querySelector("#payment-title").textContent = "Lượt giữ sân đã hết hạn.";
    document.querySelector("#payment-eyebrow").textContent = "DUCKY COURT";
    body().innerHTML = '<div class="info-note payment-expired-note">◷ Thời gian giữ sân 5 phút đã kết thúc. Ví của bạn chưa bị trừ tiền.</div><button class="btn btn-primary btn-block" type="button" data-action="payment-new">Chọn khung giờ mới <span aria-hidden="true">→</span></button>';
  }

  function tick() {
    if (!state.booking || state.booking.status !== "PENDING") return;
    const seconds = remaining(state.booking);
    const counter = document.querySelector("#payment-countdown");
    if (counter) counter.textContent = formatTime(seconds);
    if (seconds === 0 && !state.expiredRefresh && !state.busy) {
      state.expiredRefresh = true;
      refresh();
    }
  }

  function render() {
    const booking = state.booking;
    if (!booking) return;
    if (booking.status === "CANCELLED" || (booking.status === "PENDING" && remaining(booking) === 0)) {
      renderExpired();
      return;
    }
    if (booking.status !== "PENDING") {
      renderError("Lượt đặt này không còn ở trạng thái chờ thanh toán.");
      return;
    }
    document.querySelector("#payment-title").textContent = "Còn một bước là ra sân.";
    document.querySelector("#payment-eyebrow").textContent = booking.publicId;
    const available = state.wallet && Number(state.wallet.available);
    const shortage = state.wallet ? Math.max(0, Number(booking.total) - available) : null;
    const hasFunds = shortage === 0;
    const action = !state.wallet
      ? '<button class="btn btn-primary btn-block" type="button" data-action="payment-retry">Tải lại số dư ví</button>'
      : hasFunds
        ? `<button class="btn btn-primary btn-block" type="submit"${state.busy ? " disabled" : ""}>${state.busy ? "Đang thanh toán…" : `▣ Thanh toán ${escape(D.money(booking.total))}`}</button>`
        : '<button class="btn btn-primary btn-block" type="button" data-action="payment-topup">＋ Nạp thêm vào ví</button>';
    body().innerHTML = `
      <form id="payment-form">
        <div class="payment-clock"><span>◷ Thời gian giữ sân còn lại</span><strong id="payment-countdown" aria-label="Thời gian giữ sân còn lại">${formatTime(remaining(booking))}</strong></div>
        <section class="payment-booking-card" aria-label="Thông tin lượt giữ sân">
          <h3>${escape(booking.courtName)}</h3>
          <p class="muted">${escape(D.date(booking.playDate))}</p>
          <dl class="booking-detail-rows">
            <div><dt>Người đặt</dt><dd>${escape(booking.fullName)}</dd></div>
            <div><dt>Giờ chơi</dt><dd>${D.hour(booking.startHour)} – ${D.hour(Number(booking.startHour) + Number(booking.duration))}</dd></div>
            <div><dt>Thời lượng</dt><dd>${Number(booking.duration)} giờ liên tiếp</dd></div>
            <div class="detail-total"><dt>Tổng thanh toán</dt><dd>${escape(D.money(booking.total))}</dd></div>
          </dl>
        </section>
        <div class="payment-wallet-row"><span>Số dư khả dụng</span><strong>${state.wallet ? escape(D.money(available)) : "Chưa tải được"}</strong></div>
        ${shortage > 0 ? `<p class="info-note payment-funds-note">ⓘ Ví còn thiếu ${escape(D.money(shortage))}. Chờ duyệt nạp tiền không kéo dài thời gian giữ sân.</p>` : ""}
        <p class="error-note" data-form-error hidden role="alert"></p>
        <div class="payment-actions">
          ${action}
          <button class="payment-later" type="button" data-action="payment-history">Thanh toán sau trong lịch sử</button>
        </div>
        <p class="payment-fine-print">Số dư chỉ bị trừ khi thanh toán thành công.${API.mode === "demo" ? "<br>Giao dịch trong bản trải nghiệm dùng tiền minh họa." : ""}</p>
      </form>`;
    document.querySelector("#payment-form").addEventListener("submit", pay);
    clearInterval(state.timer);
    state.timer = setInterval(tick, 500);
  }

  async function refresh() {
    if (!state.id || !dialog()?.open) return;
    const request = ++state.request;
    try {
      const [bookings, wallet] = await Promise.all([API.getBookings(), API.getWallet().catch(() => null)]);
      if (request !== state.request || !dialog().open) return;
      const booking = bookings.find((item) => String(item.id) === String(state.id));
      if (!booking) throw new Error("Không tìm thấy lượt đặt của bạn.");
      state.booking = booking;
      state.wallet = wallet;
      if (booking.status === "PAID") {
        const id = state.id;
        close();
        await window.DuckyTicket.open(id);
        return;
      }
      render();
    } catch (error) {
      if (request === state.request) {
        clearInterval(state.timer);
        renderError(error.message || "Không thể tải thông tin thanh toán.");
      }
    }
  }

  async function openPayment(id) {
    await ready;
    if (!D.session) {
      D.navigate("login", { next: "history" });
      return;
    }
    state.id = id;
    state.booking = null;
    state.wallet = null;
    state.busy = false;
    state.expiredRefresh = false;
    clearInterval(state.timer);
    document.querySelector("#payment-title").textContent = "Còn một bước là ra sân.";
    document.querySelector("#payment-eyebrow").textContent = "DUCKY COURT";
    body().innerHTML = '<p class="muted" role="status">Đang tải thông tin thanh toán…</p>';
    D.modal("payment-dialog");
    await refresh();
  }

  async function pay(event) {
    event.preventDefault();
    if (state.busy || !state.booking || state.booking.status !== "PENDING") return;
    if (remaining(state.booking) === 0) {
      await refresh();
      return;
    }
    const form = event.currentTarget;
    const id = state.id;
    const submit = form.querySelector('[type="submit"]');
    D.formError(form, "");
    state.busy = true;
    submit.disabled = true;
    submit.textContent = "Đang thanh toán…";
    try {
      const booking = await API.payBooking(id);
      if (booking.status !== "PAID") throw new Error("Chưa nhận được xác nhận thanh toán. Vui lòng kiểm tra lịch sử trước khi thử lại.");
      D.notify("Đặt sân thành công.");
      if (String(state.id) === String(id) && dialog().open) {
        close();
        await window.DuckyTicket.open(id, { success: true });
      }
    } catch (error) {
      const message = error.message || "Chưa thể xác nhận thanh toán. Hãy kiểm tra lịch sử trước khi thử lại.";
      // A read after an error never retries payment; it can discover a committed payment after a lost response.
      state.busy = false;
      await refresh();
      const currentForm = document.querySelector("#payment-form");
      if (currentForm && dialog().open) D.formError(currentForm, message);
    } finally {
      state.busy = false;
      if (submit.isConnected) {
        submit.disabled = false;
        submit.textContent = `▣ Thanh toán ${D.money(state.booking?.total || 0)}`;
      }
    }
  }

  window.DuckyBooking = { openPayment };

  ready.then(() => {
    const element = dialog();
    if (!element) return;
    element.addEventListener("close", () => {
      clearInterval(state.timer);
      state.timer = null;
      state.request += 1;
    });
    element.addEventListener("click", (event) => {
      const action = event.target.closest("[data-action]")?.dataset.action;
      switch (action) {
        case "payment-close": close(); break;
        case "payment-retry": refresh(); break;
        case "payment-history": { const bookingId = state.id; close(); D.navigate("history", { bookingId }); break; }
        case "payment-new": close(); D.navigate("schedule"); break;
        case "payment-topup": close(); window.DuckyWallet.openTopup(); break;
      }
    });
    document.addEventListener("ducky:data-changed", () => {
      if (element.open && !state.busy) refresh();
    });
    document.addEventListener("ducky:session-changed", () => {
      if (!D.session && element.open) close();
    });
  });
})();
