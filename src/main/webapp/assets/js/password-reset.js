"use strict";
(() => {
  const page = document.querySelector("[data-reset-page]");
  if (!page) return;
  const forms = ["reset-email-form", "reset-code-form", "reset-password-form"].map(id => document.getElementById(id));
  const status = document.getElementById("reset-status");
  const resend = document.getElementById("reset-resend");
  const base = document.querySelector('meta[name="ducky-base"]').content;
  let email = "", busy = false, resendAt = 0;

  function showStep(step) {
    forms.forEach((form, index) => { form.hidden = index !== step; });
    forms[step].querySelector("input").focus();
  }

  function note(message) { status.textContent = message; status.hidden = !message; }
  function error(form, message = "") {
    const target = form.querySelector("[data-form-error]");
    target.textContent = message;
    target.hidden = !message;
  }

  async function post(path, payload) {
    // Always use real server endpoints, even if another page had demo mode enabled.
    const csrf = document.querySelector('meta[name="csrf-token"]');
    const response = await fetch(base + path, {
      method: "POST", credentials: "same-origin",
      headers: { "Content-Type": "application/json", "X-CSRF-Token": csrf.content, "Accept": "application/json" },
      body: JSON.stringify(payload)
    });
    const token = response.headers.get("X-CSRF-Token");
    if (token) csrf.content = token;
    if (!response.headers.get("Content-Type")?.includes("application/json")) throw new Error("Máy chủ chưa sẵn sàng. Vui lòng thử lại.");
    const result = await response.json();
    if (!response.ok || !result.success) throw new Error(result.message || "Chưa thể thực hiện yêu cầu.");
    return result.data;
  }

  function cooldown() {
    const seconds = Math.max(0, Math.ceil((resendAt - Date.now()) / 1000));
    resend.disabled = busy || seconds > 0;
    resend.textContent = seconds ? `Gửi lại sau ${seconds}s` : "Gửi lại mã";
  }

  async function run(form, action) {
    if (busy) return;
    busy = true;
    forms.forEach(item => item.querySelectorAll("button").forEach(button => { button.disabled = true; }));
    form.setAttribute("aria-busy", "true");
    error(form);
    try { await action(); }
    catch (failure) { error(form, failure.message || "Không thể kết nối máy chủ."); }
    finally {
      busy = false;
      form.removeAttribute("aria-busy");
      forms.forEach(item => item.querySelectorAll("button").forEach(button => { button.disabled = false; }));
      cooldown();
    }
  }

  async function sendCode() {
    const result = await post("/api/auth/forgot-password", { email });
    resendAt = Date.now() + 60000;
    forms[1].reset();
    note(result.message);
    showStep(1);
  }

  forms[0].addEventListener("submit", event => {
    event.preventDefault();
    if (!forms[0].reportValidity()) return;
    email = forms[0].elements.email.value.trim();
    run(forms[0], sendCode);
  });
  forms[1].addEventListener("submit", event => {
    event.preventDefault();
    if (!forms[1].reportValidity()) return;
    run(forms[1], async () => {
      const result = await post("/api/auth/reset-verify", { code: forms[1].elements.code.value });
      forms[1].reset();
      note(result.message);
      showStep(2);
    });
  });
  forms[2].addEventListener("submit", event => {
    event.preventDefault();
    const fields = forms[2].elements;
    if (!forms[2].reportValidity()) return;
    if (fields.password.value !== fields.confirmPassword.value) { error(forms[2], "Mật khẩu nhập lại chưa khớp."); return; }
    run(forms[2], async () => {
      await post("/api/auth/reset-password", { password: fields.password.value, confirmPassword: fields.confirmPassword.value });
      forms[2].reset();
      window.location.replace(base + "/auth/login?passwordReset=success");
    });
  });
  resend.addEventListener("click", () => { if (!resend.disabled) run(forms[1], sendCode); });
  document.getElementById("reset-change-email").addEventListener("click", () => { note(""); showStep(0); });
  forms[1].elements.code.addEventListener("input", event => { event.target.value = event.target.value.replace(/\D/g, "").slice(0, 6); });
  window.setInterval(cooldown, 1000);
})();
