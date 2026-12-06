<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container admin-page" data-page="admin" data-admin="withdrawals">
  <header class="page-heading"><p class="eyebrow">Quản trị Ducky Court</p><h1 class="page-title">Yêu cầu rút tiền.</h1><p class="page-subtitle">Chuyển tiền đến đúng người nhận trước khi đánh dấu hoàn tất. Từ chối sẽ giải khóa tiền trong ví.</p></header>
  <%@ include file="navigation.jspf" %>
  <div class="admin-toolbar"><button class="btn btn-ghost" type="button" data-admin-refresh>Làm mới</button></div>
  <section class="surface admin-card"><div class="table-wrap" id="admin-withdrawals-results" aria-live="polite"><p class="muted">Đang tải yêu cầu…</p></div></section>
  <dialog class="modal" id="admin-withdrawal-confirm"><div class="modal-head"><h2 data-withdrawal-title>Xử lí yêu cầu</h2><button class="close-button" type="button" data-close-dialog aria-label="Đóng">×</button></div><form class="modal-body" id="admin-withdrawal-form"><p data-withdrawal-summary></p><label class="field">Lý do / ghi chú<textarea class="field-input" name="reason" maxlength="500" required></textarea></label><label class="admin-checkbox"><input type="checkbox" name="confirmed" required><span data-withdrawal-confirm-label>Tôi xác nhận thông tin xử lí chính xác.</span></label><div class="modal-actions"><button class="btn btn-ghost" type="button" data-close-dialog>Quay lại</button><button class="btn btn-primary" type="submit">Xác nhận</button></div><p class="error-note" data-form-error role="alert" hidden></p></form></dialog>
</main>
<%@ include file="../fragments/footer.jspf" %>
