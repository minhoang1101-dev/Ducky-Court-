<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container auth-page" id="main-content" data-page="login">
  <section class="auth-layout" aria-labelledby="login-title">
    <div class="auth-visual">
      <p class="auth-kicker"><span aria-hidden="true"></span>MỘT SÂN CẦU · NHIỀU KẾT NỐI</p>
      <h1 class="auth-visual-title">Đừng để cuộc hẹn <br>chỉ nằm trong <br><span>nhóm chat.</span></h1>
      <p class="auth-visual-copy">Chọn sân. Rủ bạn. Ra chơi.<br>Ducky Court lo phần đặt lịch.</p>
      <img class="auth-court-art" src="${pageContext.request.contextPath}/assets/images/court.svg" alt="" aria-hidden="true">
    </div>
    <div class="auth-content auth-content-login">
      <div class="auth-heading">
        <h2 id="login-title">Mừng bạn trở lại.</h2>
        <p>Đăng nhập để tiếp tục những cuộc hẹn trên sân.</p>
      </div>
      <form id="login-form" class="auth-form" method="post" novalidate>
        <p class="info-note" id="password-reset-success" role="status" hidden>Đổi mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới.</p>
        <input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
        <div class="field">
          <label class="field-label" for="login-email">Email</label>
          <input class="field-input" id="login-email" name="email" type="email" autocomplete="username" placeholder="you@example.com" maxlength="254" required data-label="email">
        </div>
        <div class="field">
          <label class="field-label" for="login-password" data-login-password-label>Mật khẩu</label>
          <div class="auth-password-field">
            <input class="field-input" id="login-password" name="password" type="password" autocomplete="current-password" placeholder="Nhập mật khẩu của bạn" maxlength="128" required data-label="mật khẩu">
            <button class="auth-password-toggle" type="button" data-password-toggle="login-password" aria-label="Hiện mật khẩu" aria-pressed="false">Hiện</button>
          </div>
        </div>
        <a class="text-button" href="${pageContext.request.contextPath}/auth/forgot-password">Quên mật khẩu?</a>
        <p class="error-note auth-form-error" data-form-error role="alert" aria-live="polite" hidden></p>
        <button class="btn btn-primary btn-block" type="submit"><span data-button-label>Đăng nhập</span><span aria-hidden="true">→</span></button>
        <button class="btn btn-ghost btn-block auth-demo-button" type="button" data-use-demo>Dùng tài khoản mẫu Ducky</button>
      </form>
      <p class="auth-switch">Lần đầu ra sân cùng Ducky? <a href="${pageContext.request.contextPath}/auth/register" data-route="register">Đăng ký</a></p>
      <p class="info-note auth-mode-note" data-auth-mode-note>Thông tin đăng nhập sẽ được kiểm tra bởi máy chủ. Tài khoản mẫu chỉ dùng trong bản trải nghiệm.</p>
    </div>
  </section>
</main>
<%@ include file="../fragments/footer.jspf" %>
