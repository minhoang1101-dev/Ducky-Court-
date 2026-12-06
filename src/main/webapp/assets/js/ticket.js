"use strict";

(() => {
  const D = window.Ducky;
  const API = window.DuckyAPI;
  const ready = Promise.resolve(D.readyPromise || D.ready);
  const state = { ticket: null, qr: null, request: 0 };
  const escape = (value) => D.escape(String(value ?? ""));
  const isDemo = () => API.mode === "demo";
  const dialog = () => document.querySelector("#ticket-dialog");

  function makeQr(token) {
    if (typeof window.qrcode !== "function") throw new Error("Chưa tải được bộ tạo QR. Vui lòng tải lại trang để xem vé.");
    const qr = window.qrcode(0, "M");
    qr.addData(String(token), "Byte");
    qr.make();
    const count = qr.getModuleCount();
    const path = [];
    for (let row = 0; row < count; row += 1) {
      for (let column = 0; column < count; column += 1) {
        if (qr.isDark(row, column)) path.push(`M${column + 4},${row + 4}h1v1h-1z`);
      }
    }
    return { size: count + 8, path: path.join("") };
  }

  function qrSvg(qr, attributes = "") {
    return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${qr.size} ${qr.size}" shape-rendering="crispEdges" role="img" aria-label="Mã QR vé đặt sân" ${attributes}><rect width="${qr.size}" height="${qr.size}" fill="#fff"/><path d="${qr.path}" fill="#102c20"/></svg>`;
  }

  function render(ticket, { success = false } = {}) {
    const range = `${D.hour(ticket.startHour)} – ${D.hour(Number(ticket.startHour) + Number(ticket.duration))}`;
    const demoLabel = isDemo() ? '<p class="ticket-demo-label">VÉ MINH HỌA · KHÔNG CÓ GIÁ TRỊ SỬ DỤNG</p>' : "";
    document.querySelector("#ticket-body").innerHTML = `
      ${success ? '<p class="ticket-success-message" role="status">✓ Đặt sân thành công!</p>' : ""}
      <section class="ticket-stub" aria-label="Vé đặt sân đã thanh toán">
        <header class="ticket-stub-heading"><span class="pill pill-paid">• Đã đặt</span><h3>${escape(ticket.courtName)}</h3><p>${escape(D.date(ticket.playDate))} · ${range}</p></header>
        <div class="ticket-qr-zone"><div class="ticket-qr">${qrSvg(state.qr)}</div><p class="ticket-code">${escape(ticket.publicId || ticket.code)}</p>${demoLabel}</div>
        <div class="ticket-perforation" aria-hidden="true"></div>
        <div class="ticket-details">
          <dl class="booking-detail-rows">
            <div><dt>Người đặt</dt><dd>${escape(ticket.fullName)}</dd></div>
            
            <div><dt>Thời lượng</dt><dd>${Number(ticket.duration)} giờ</dd></div>
            <div><dt>Đã thanh toán</dt><dd>${escape(D.money(ticket.total))}</dd></div>
          </dl>
        </div>
      </section>
      <p class="ticket-instructions">${isDemo() ? "Vé minh họa của bản trải nghiệm." : "Khi sử dụng thật, đưa QR cho quản lý để kiểm tra."}<br>Vé có thể được xem và quét nhiều lần.</p>
      <div class="ticket-buttons"><button class="btn btn-ghost" type="button" data-action="ticket-close">Đóng vé</button><button class="btn btn-primary" type="button" data-action="ticket-download">↓ ${isDemo() ? "Tải vé mẫu" : "Tải vé"}</button></div>`;
  }

  async function open(id, options = {}) {
    await ready;
    if (!D.session) {
      D.navigate("login", { next: "history" });
      return;
    }
    const request = ++state.request;
    state.ticket = null;
    state.qr = null;
    document.querySelector("#ticket-body").innerHTML = '<p class="muted" role="status">Đang tải vé của bạn…</p>';
    D.modal("ticket-dialog");
    try {
      const ticket = await API.getTicket(id);
      if (request !== state.request || !dialog().open) return;
      if (ticket.status !== "PAID") throw new Error("Chỉ lượt đặt đã thanh toán mới có vé QR.");
      const token = ticket.token || ticket.code;
      if (!token) throw new Error("Vé chưa có mã xác thực. Vui lòng thử lại sau.");
      // Demo payloads are never presented as usable tickets in live mode.
      if (!isDemo() && String(token).startsWith("DUCKY-DEMO:")) throw new Error("Mã vé minh họa không có giá trị sử dụng.");
      state.qr = makeQr(token);
      state.ticket = ticket;
      render(ticket, options);
    } catch (error) {
      if (request !== state.request) return;
      document.querySelector("#ticket-body").innerHTML = `<div class="error-note" role="alert">${escape(error.message || "Không thể tải vé.")}</div><div class="ticket-buttons"><button class="btn btn-ghost" type="button" data-action="ticket-close">Đóng</button><button class="btn btn-primary" type="button" data-action="ticket-retry" data-booking-id="${escape(id)}">Thử lại</button></div>`;
    }
  }

  function wrapText(value, limit = 31) {
    const words = String(value ?? "").trim().split(/\s+/);
    const lines = [];
    let current = "";
    for (const word of words) {
      if (current && current.length + word.length + 1 > limit) {
        lines.push(current);
        current = "";
      }
      if (word.length > limit) {
        if (current) lines.push(current);
        for (let offset = 0; offset < word.length; offset += limit) lines.push(word.slice(offset, offset + limit));
        current = "";
      } else current = current ? `${current} ${word}` : word;
    }
    if (current) lines.push(current);
    return lines.length ? lines : ["—"];
  }

  function download() {
    const ticket = state.ticket;
    if (!ticket || ticket.status !== "PAID" || !state.qr) return;
    const xml = (value) => String(value ?? "").replace(/[&<>"']/g, (char) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&apos;" })[char]);
    const fields = [
      ["Người đặt", ticket.fullName],
      ["Thời lượng", `${ticket.duration} giờ`],
      ["Đã thanh toán", D.money(ticket.total)]
    ];
    let y = 510;
    const detailMarkup = fields.map(([label, value]) => {
      const lines = wrapText(value);
      const text = `<text x="48" y="${y}" font-size="12" fill="#8c9b7c">${xml(label)}</text><text x="512" y="${y}" text-anchor="end" font-size="13" font-weight="600" fill="#24452e">${lines.map((line, index) => `<tspan x="512" dy="${index ? 19 : 0}">${xml(line)}</tspan>`).join("")}</text>`;
      y += 35 + Math.max(0, lines.length - 1) * 19;
      return text;
    }).join("");
    const height = y + 64;
    const title = `${ticket.courtName} · ${ticket.publicId || ticket.code}`;
    const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="560" height="${height}" viewBox="0 0 560 ${height}">
      <title>${xml(title)}</title><rect width="560" height="${height}" rx="24" fill="#f6f9ef"/>
      <rect x="20" y="20" width="520" height="${height - 40}" rx="20" fill="#fff" stroke="#dfe6d5"/>
      <path d="M40 20h480a20 20 0 0 1 20 20v145H20V40a20 20 0 0 1 20-20" fill="#153f30"/>
      <g font-family="Arial, sans-serif"><text x="280" y="53" text-anchor="middle" font-size="10" letter-spacing="3" fill="#bed898">DUCKY COURT · ĐÃ ĐẶT</text>
      <text x="280" y="103" text-anchor="middle" font-size="32" font-weight="700" fill="#fff">${xml(ticket.courtName)}</text>
      <text x="280" y="139" text-anchor="middle" font-size="13" fill="#c1d2b2">${xml(D.date(ticket.playDate))} · ${xml(D.hour(ticket.startHour))} – ${xml(D.hour(Number(ticket.startHour) + Number(ticket.duration)))}</text>
      ${qrSvg(state.qr, 'x="165" y="198" width="230" height="230"')}
      <text x="280" y="451" text-anchor="middle" font-size="12" font-weight="700" letter-spacing="2" fill="#24452e">${xml(ticket.publicId || ticket.code)}</text>
      ${isDemo() ? '<text x="280" y="474" text-anchor="middle" font-size="9" letter-spacing="1" fill="#8c9b7c">VÉ MINH HỌA · KHÔNG CÓ GIÁ TRỊ SỬ DỤNG</text>' : ""}
      <path d="M20 490h520" stroke="#dfe6d5" stroke-dasharray="4 4"/>
      ${detailMarkup}<text x="280" y="${height - 37}" text-anchor="middle" font-size="10" fill="#91a17d">${isDemo() ? "Vé mẫu được tạo trên trình duyệt · Ducky Court" : "Vé được xem và quét nhiều lần · Ducky Court"}</text></g></svg>`;
    const blob = new Blob([svg], { type: "image/svg+xml;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `${isDemo() ? "ve-mau" : "ve"}-${String(ticket.publicId || ticket.id).replace(/[^a-z0-9_-]/gi, "_")}.svg`;
    document.body.append(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    D.notify(isDemo() ? "Đã tải vé mẫu SVG." : "Đã tải vé SVG.");
  }

  window.DuckyTicket = { open };

  ready.then(() => {
    const element = dialog();
    if (!element) return;
    element.addEventListener("close", () => { state.request += 1; });
    element.addEventListener("click", (event) => {
      const button = event.target.closest("[data-action]");
      switch (button?.dataset.action) {
        case "ticket-close": D.closeModal("ticket-dialog"); break;
        case "ticket-download": download(); break;
        case "ticket-retry": open(button.dataset.bookingId); break;
      }
    });
    document.addEventListener("ducky:session-changed", () => {
      if (!D.session && element.open) D.closeModal("ticket-dialog");
    });
  });
})();
