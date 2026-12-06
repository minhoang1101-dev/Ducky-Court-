<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container auth-page" id="main-content" data-reset-page>
  <section class="auth-layout" aria-labelledby="reset-title">
    <div class="auth-visual">
      <p class="auth-kicker"><span aria-hidden="true"></span>MỘT SÂN CẦU · NHIỀU KẾT NỐI</p>
      <h1 class="auth-visual-title">Trở lại sân.<br>Tiếp tục những<br><span>cuộc hẹn.</span></h1>
      <p class="auth-visual-copy">Lấy lại quyền truy cập bằng email của bạn.</p>
      <img class="auth-court-art" src="${pageContext.request.contextPath}/assets/images/court.svg" alt="" aria-hidden="true">
    </div>
    <div class="auth-content auth-content-login">
      <div class="auth-heading">
        <h2 id="reset-title">Quên mật khẩu?</h2>
        <p>Nhập email của bạn để nhận mã đặt lại mật khẩu.</p>
      </div>
      <p class="info-note" id="reset-status" role="status" aria-live="polite" hidden></p>
      <form id="reset-email-form" class="auth-form" method="post">
        <div class="field">
          <label class="field-label" for="reset-email">Email</label>
          <input class="field-input" id="reset-email" name="email" type="email" maxlength="254" placeholder="Nhập email của bạn" autocomplete="email" required>
        </div>
        <p class="error-note auth-form-error" data-form-error role="alert" hidden></p>
        <button class="btn btn-primary btn-block" type="submit">Gửi mã xác minh →</button>
      </form>
      <form id="reset-code-form" class="auth-form" method="post" hidden>
        <div class="field">
          <label class="field-label" for="reset-code">Mã xác minh</label>
          <input class="field-input" id="reset-code" name="code" type="text" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" autocomplete="one-time-code" placeholder="6 chữ số" required>
          <p class="field-hint">Mã có hiệu lực 10 phút. Tối đa 5 lần nhập sai.</p>
        </div>
        <p class="error-note auth-form-error" data-form-error role="alert" hidden></p>
        <button class="btn btn-primary btn-block" type="submit">Xác minh mã →</button>
        <button class="btn btn-ghost btn-block" id="reset-resend" type="button">Gửi lại mã</button>
        <button class="text-button" id="reset-change-email" type="button">Nhập email khác</button>
      </form>
      <form id="reset-password-form" class="auth-form" method="post" hidden>
        <div class="field">
          <label class="field-label" for="reset-password">Mật khẩu mới</label>
          <input class="field-input" id="reset-password" name="password" type="password" minlength="8" maxlength="128" autocomplete="new-password" required>
          <p class="field-hint">Mật khẩu từ 8 đến 128 ký tự.</p>
        </div>
        <div class="field">
          <label class="field-label" for="reset-confirm">Xác nhận mật khẩu mới</label>
          <input class="field-input" id="reset-confirm" name="confirmPassword" type="password" minlength="8" maxlength="128" autocomplete="new-password" required>
        </div>
        <p class="error-note auth-form-error" data-form-error role="alert" hidden></p>
        <button class="btn btn-primary btn-block" type="submit">Đổi mật khẩu →</button>
        <a class="text-button" href="${pageContext.request.contextPath}/auth/forgot-password">Yêu cầu mã mới</a>
      </form>
      <p class="auth-switch"><a href="${pageContext.request.contextPath}/auth/login">Quay lại đăng nhập</a></p>
    </div>
  </section>
</main>
<script src="${pageContext.request.contextPath}/assets/js/password-reset.js?v=${applicationScope.assetVersion}" defer></script>
<%@ include file="../fragments/footer.jspf" %>
