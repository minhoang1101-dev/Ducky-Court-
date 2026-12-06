"use strict";

// UI04–09. All authentication state and demo persistence belong to the API adapter.
(() => {
  const page = document.querySelector(".auth-page[data-page]");
  if (!page) return;

  const Ducky = window.Ducky;
  if (!Ducky) return;
  const api = () => window.DuckyAPI || Ducky.api;
  const isDemo = () => api()?.mode === "demo";
  const pageName = page.dataset.page;
  let pendingRegistration = null;
  let resendBusy = false;
  let resendTimer = null;
  let initialized = false;
  // Never allow a native form submission while the session/config request is still loading.
  page.addEventListener("submit", (event) => {
    if (!initialized) {
      event.preventDefault();
      event.stopImmediatePropagation();
      showError(event.target, "Đang kết nối máy chủ. Vui lòng thử lại sau giây lát.");
    }
  }, true);

  function showError(form, message = "") {
    Ducky.formError(form, message);
    const note = form.querySelector("[data-form-error]");
    if (note) note.hidden = !message;
  }

  function messageOf(error) {
    return error?.message || "Chưa thể kết nối dịch vụ. Bạn vui lòng thử lại sau.";
  }

  function setBusy(form, busy, busyLabel) {
    const button = form.querySelector('button[type="submit"]');
    if (!button) return;
    const label = button.querySelector("[data-button-label]");
    if (label) {
      label.dataset.idleLabel ||= label.textContent;
      label.textContent = busy ? busyLabel : label.dataset.idleLabel;
    }
    form.setAttribute("aria-busy", String(busy));
    button.disabled = busy;
  }

  function focusError(form, input, message) {
    input.setAttribute("aria-invalid", "true");
    showError(form, message);
    input.focus();
    return false;
  }

  function validateRequired(form) {
    for (const input of form.querySelectorAll("input[required]")) {
      if (!input.value.trim()) return focusError(form, input, `Bạn vui lòng nhập ${input.dataset.label}.`);
      if (input.type === "email" && input.validity.typeMismatch) {
        return focusError(form, input, "Email chưa đúng định dạng. Bạn thử kiểm tra lại nhé.");
      }
    }
    return true;
  }

  function continuation() {
    const query = new URLSearchParams(window.location.search);
    const requested = query.get("next") || query.get("returnTo");
    const route = new Set(["home", "schedule", "history", "wallet"]).has(requested) ? requested : "home";
    const params = {};
    for (const name of ["date", "courtId", "startHour", "duration"]) {
      const value = query.get(name);
      if (value && value.length <= 100) params[name] = value;
    }
    return { route, params };
  }

  function authFlowParams() {
    const next = continuation();
    return { next: next.route, ...next.params };
  }

  function continueAfterAuthentication(user) {
    if (user?.role === "ADMIN") { location.assign(api().base + "/admin/check-in"); return; }
    const next = continuation();
    Ducky.navigate(next.route, next.params);
  }

  function bindAuthLinks() {
    page.querySelectorAll('a[data-route="login"], a[data-route="register"]').forEach((link) => {
      link.href = Ducky.url(link.dataset.route, authFlowParams());
      link.addEventListener("click", (event) => {
        if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
        event.preventDefault();
        event.stopPropagation();
        Ducky.navigate(link.dataset.route, authFlowParams());
      });
    });
  }

  function updateModeHints() {
    const note = page.querySelector("[data-auth-mode-note]");
    if (pageName === "login") {
      const label = page.querySelector("[data-login-password-label]");
      const password = page.querySelector("#login-password");
      label.textContent = isDemo() ? "Mật khẩu minh họa" : "Mật khẩu";
      password.placeholder = isDemo() ? "Nhập mật khẩu bất kỳ để thử" : "Nhập mật khẩu của bạn";
      note.textContent = isDemo()
        ? "Đăng nhập mô phỏng cho tài khoản trên trình duyệt này. Không nhập mật khẩu thật."
        : "Thông tin đăng nhập sẽ được kiểm tra bởi máy chủ. Tài khoản mẫu chỉ dùng trong bản trải nghiệm.";
    } else if (pageName === "register") {
      note.textContent = isDemo()
        ? "Bản trải nghiệm: không nhập mật khẩu thật. Xác minh email được mô phỏng, không gửi email."
        : Ducky.config?.emailVerificationRequired ? "Dùng email bạn có thể truy cập để nhận mã xác minh tài khoản." : "Đăng ký bằng email và mật khẩu, không cần mã OTP.";
      page.querySelector("[data-email-domain-hint]").textContent = "Nhập email của bạn.";
    } else {
      note.textContent = isDemo()
        ? "Không có email thật được gửi. Dùng mã 123456 để xem bước xác minh trong bản trải nghiệm."
        : "Dùng mã gửi đến email đăng ký của bạn. Mã, thời hạn và số lần thử được kiểm tra bởi máy chủ.";
    }
  }

  function bindPasswordToggles() {
    page.querySelectorAll("[data-password-toggle]").forEach((button) => {
      button.addEventListener("click", () => {
        const input = document.getElementById(button.dataset.passwordToggle);
        const visible = input.type === "password";
        input.type = visible ? "text" : "password";
        button.textContent = visible ? "Ẩn" : "Hiện";
        button.setAttribute("aria-label", visible ? "Ẩn mật khẩu" : "Hiện mật khẩu");
        button.setAttribute("aria-pressed", String(visible));
      });
    });
  }

  function bindLogin() {
    if (new URLSearchParams(location.search).get("passwordReset") === "success") {
      page.querySelector("#password-reset-success").hidden = false;
    }
    const form = page.querySelector("#login-form");
    const demoButton = page.querySelector("[data-use-demo]");
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      if (form.getAttribute("aria-busy") === "true" || !validateRequired(form)) return;
      showError(form);
      setBusy(form, true, "Đang đăng nhập…");
      demoButton.disabled = true;
      try {
        const user = await api().login({ email: form.elements.email.value.trim(), password: form.elements.password.value });
        form.elements.password.value = "";
        if (user?.verificationRequired) {
          Ducky.navigate("verify-email", authFlowParams());
          return;
        }
        Ducky.notify(isDemo() ? "Bạn đã đăng nhập trong bản trải nghiệm." : "Đăng nhập thành công.");
        continueAfterAuthentication(user);
      } catch (error) {
        showError(form, messageOf(error));
      } finally {
        setBusy(form, false);
        demoButton.disabled = false;
      }
    });
    demoButton.addEventListener("click", async () => {
      if (demoButton.disabled) return;
      showError(form);
      demoButton.disabled = true;
      setBusy(form, true, "Đang mở tài khoản mẫu…");
      try {
        await Ducky.enableDemo();
        await api().useDemoAccount();
        form.elements.password.value = "";
        Ducky.notify("Đang dùng tài khoản mẫu Ducky. Đây là dữ liệu trải nghiệm.");
        continueAfterAuthentication();
      } catch (error) {
        showError(form, messageOf(error));
      } finally {
        setBusy(form, false);
        demoButton.disabled = false;
        updateModeHints();
      }
    });
  }

  function bindRegister() {
    const form = page.querySelector("#register-form");
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      if (form.getAttribute("aria-busy") === "true" || !validateRequired(form)) return;
      const fields = form.elements;
      const phone = fields.phone.value.trim();
      if (!/^\+?\d{9,15}$/.test(phone.replace(/[\s().-]/g, ""))) {
        focusError(form, fields.phone, "Số điện thoại cần có từ 9 đến 15 chữ số.");
        return;
      }
      if (fields.password.value.length < 8 || fields.password.value.length > 128) {
        focusError(form, fields.password, "Bạn hãy nhập mật khẩu từ 8 đến 128 ký tự để tiếp tục.");
        return;
      }
      if (fields.password.value !== fields.confirmPassword.value) {
        focusError(form, fields.confirmPassword, "Mật khẩu nhập lại chưa khớp.");
        return;
      }
      showError(form);
      setBusy(form, true, "Đang tạo tài khoản…");
      try {
        const registered = await api().register({
          fullName: fields.fullName.value.trim(),
          email: fields.email.value.trim(),
          phone,
          password: fields.password.value
        });
        fields.password.value = "";
        fields.confirmPassword.value = "";
        if (registered?.verified) {
          Ducky.notify("Tạo tài khoản thành công.");
          continueAfterAuthentication(registered);
          return;
        }
        Ducky.notify(isDemo() ? "Đã tạo yêu cầu đăng ký mẫu. Dùng mã 123456 để xác minh." : "Hãy kiểm tra email để tiếp tục xác minh.");
        Ducky.navigate("verify-email", authFlowParams());
      } catch (error) {
        showError(form, messageOf(error));
      } finally {
        setBusy(form, false);
      }
    });
  }

  function timestamp(value) {
    if (typeof value === "number") return value;
    if (!value) return NaN;
    const number = Number(value);
    return Number.isFinite(number) ? number : Date.parse(value);
  }

  function updateResendButton() {
    const button = page.querySelector("[data-resend-code]");
    const lastSent = timestamp(pendingRegistration?.lastSentAt);
    const remaining = Number.isFinite(lastSent) ? Math.max(0, Math.ceil((lastSent + 60000 - Date.now()) / 1000)) : 0;
    button.disabled = !pendingRegistration || resendBusy || remaining > 0;
    button.textContent = resendBusy ? "Đang gửi lại…" : remaining > 0 ? `Gửi lại sau ${remaining}s` : "Gửi lại mã";
  }

  async function refreshPendingRegistration() {
    pendingRegistration = await api().getPendingRegistration();
    const email = page.querySelector("[data-verification-email]");
    email.textContent = pendingRegistration?.email || "email của bạn";
    page.querySelector('#verify-form button[type="submit"]').disabled = !pendingRegistration;
    updateResendButton();
  }

  async function bindVerification() {
    const form = page.querySelector("#verify-form");
    const codeInput = page.querySelector("#verify-code");
    const resendButton = page.querySelector("[data-resend-code]");
    try {
      await refreshPendingRegistration();
      if (!pendingRegistration) showError(form, "Chưa có yêu cầu xác minh. Bạn vui lòng đăng ký trước.");
    } catch (error) {
      showError(form, messageOf(error));
      form.querySelector('button[type="submit"]').disabled = true;
    }
    codeInput.addEventListener("input", () => { codeInput.value = codeInput.value.replace(/\D/g, "").slice(0, 6); });
    form.addEventListener("submit", async (event) => {
      event.preventDefault();
      if (form.getAttribute("aria-busy") === "true") return;
      if (!pendingRegistration) {
        showError(form, "Chưa có yêu cầu xác minh. Bạn vui lòng đăng ký trước.");
        return;
      }
      if (!/^\d{6}$/.test(codeInput.value)) {
        focusError(form, codeInput, "Mã xác minh cần đủ 6 chữ số.");
        return;
      }
      showError(form);
      setBusy(form, true, "Đang xác minh…");
      try {
        await api().verifyEmail({ code: codeInput.value });
        codeInput.value = "";
        Ducky.notify(isDemo() ? "Đã xác minh tài khoản trong bản trải nghiệm." : "Xác minh email thành công.");
        continueAfterAuthentication();
      } catch (error) {
        focusError(form, codeInput, messageOf(error));
      } finally {
        setBusy(form, false);
      }
    });
    resendButton.addEventListener("click", async () => {
      if (resendButton.disabled || resendBusy) return;
      resendBusy = true;
      updateResendButton();
      showError(form);
      try {
        await api().resendVerification();
        await refreshPendingRegistration();
        codeInput.value = "";
        codeInput.removeAttribute("aria-invalid");
        Ducky.notify(isDemo() ? "Đã làm mới mã mẫu 123456. Không có email thật được gửi." : "Đã gửi lại mã xác minh.");
      } catch (error) {
        showError(form, messageOf(error));
      } finally {
        resendBusy = false;
        updateResendButton();
      }
    });
    resendTimer = window.setInterval(updateResendButton, 1000);
    // Native navigation disposes timers; BFCache freezes and resumes them without clearing.
  }

  async function initialize() {
    updateModeHints();
    bindPasswordToggles();
    bindAuthLinks();
    page.querySelectorAll("form input").forEach((input) => {
      input.addEventListener("input", () => {
        input.removeAttribute("aria-invalid");
        showError(input.form);
      });
    });
    if (pageName === "login") bindLogin();
    else if (pageName === "register") bindRegister();
    else await bindVerification();
    initialized = true;
    page.querySelectorAll("form").forEach(form => { form.dataset.ready = "true"; });
    window.addEventListener("ducky:modechanged", updateModeHints);
    window.addEventListener("modechanged", updateModeHints);
  }

  Promise.resolve(Ducky.readyPromise || Ducky.ready).then(initialize).catch((error) => {
    const form = page.querySelector("form");
    if (form) showError(form, messageOf(error));
  });
})();
