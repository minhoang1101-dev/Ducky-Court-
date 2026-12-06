<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container admin-page" data-page="admin" data-admin="check-in">
  <header class="page-heading"><p class="eyebrow">Quản trị Ducky Court</p><h1 class="page-title">Kiểm tra vé.</h1><p class="page-subtitle">Quét QR để xem thông tin lượt đặt đã thanh toán. Vé có thể được kiểm tra nhiều lần.</p></header>
  <%@ include file="navigation.jspf" %>
  <div class="admin-columns">
    <section class="surface admin-card"><h2>Quét mã QR</h2><video id="checkin-video" playsinline muted hidden aria-label="Camera quét vé"></video><canvas id="checkin-canvas" hidden></canvas>
      <div class="admin-actions"><button class="btn btn-primary" type="button" id="camera-start">Mở camera</button><button class="btn btn-ghost" type="button" id="camera-stop" disabled>Tắt camera</button></div>
      <p class="field-help">Cho phép truy cập camera khi được hỏi. Camera cần HTTPS hoặc localhost.</p>
      <label class="field">Ảnh QR<input class="field-input" id="qr-file" type="file" accept="image/*"></label>
      <form id="checkin-form"><label class="field">Mã vé<input class="field-input" name="token" required maxlength="512" autocomplete="off" placeholder="Quét QR hoặc nhập mã xác thực vé"></label><button class="btn btn-primary" type="submit">Kiểm tra vé</button></form>
    </section>
    <section class="surface admin-card" id="checkin-result" aria-live="polite"><div class="empty-state"><h2>Sẵn sàng đón người chơi.</h2><p>Thông tin vé hợp lệ sẽ xuất hiện tại đây.</p></div></section>
  </div>
</main>
<%@ include file="../fragments/footer.jspf" %>
