<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container auth-page" id="main-content" data-page="verify-email">
  <section class="auth-layout" aria-labelledby="verify-title">
    <div class="auth-visual">
      <p class="auth-kicker"><span aria-hidden="true"></span>MỘT SÂN CẦU · NHIỀU KẾT NỐI</p>
      <h1 class="auth-visual-title">Đừng để cuộc hẹn <br>chỉ nằm trong <br><span>nhóm chat.</span></h1>
      <p class="auth-visual-copy">Chọn sân. Rủ bạn. Ra chơi.<br>Ducky Court lo phần đặt lịch.</p>
      <img class="auth-court-art" src="${pageContext.request.contextPath}/assets/images/court.svg" alt="" aria-hidden="true">
    </div>
    <div class="auth-content auth-content-verify">
      <div class="auth-mail-icon" aria-hidden="true"><svg viewBox="0 0 24 24" fill="none"><path d="M4 6h16v12H4z" stroke="currentColor" stroke-width="1.4"/><path d="m4 6 8 6 8-6" stroke="currentColor" stroke-width="1.4"/></svg></div>
      <div class="auth-heading">
        <h2 id="verify-title">Xác minh email.</h2>
        <p>Nhập mã xác minh cho <strong data-verification-email>email của bạn</strong>.</p>
      </div>
      <form id="verify-form" class="auth-form" method="post" novalidate>
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="field">
          <label class="field-label" for="verify-code">Mã xác minh 6 chữ số</label>
          <input class="field-input auth-code-input" id="verify-code" name="code" type="text" inputmode="numeric" autocomplete="one-time-code" placeholder="000000" pattern="[0-9]{6}" minlength="6" maxlength="6" required data-label="mã xác minh" aria-describedby="verify-mode-hint" spellcheck="false">
        </div>
        <p class="error-note auth-form-error" data-form-error role="alert" aria-live="polite" hidden></p>
        <button class="btn btn-primary btn-block" type="submit"><span data-button-label>Xác minh tài khoản</span><span aria-hidden="true">✓</span></button>
      </form>
      <p class="info-note auth-mode-note" id="verify-mode-hint" data-auth-mode-note>Mã xác minh và thời hạn được kiểm tra bởi máy chủ.</p>
      <div class="auth-resend-row"><span class="muted">Chưa nhận được mã?</span><button class="auth-text-button" type="button" data-resend-code disabled>Gửi lại mã</button></div>
      <p class="auth-switch auth-switch-back"><a href="${pageContext.request.contextPath}/auth/register" data-route="register">Quay lại đăng ký</a></p>
    </div>
  </section>
</main>
<%@ include file="../fragments/footer.jspf" %>
