<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container admin-page" data-page="admin" data-admin="topups">
  <header class="page-heading"><p class="eyebrow">Quản trị Ducky Court</p><h1 class="page-title">Yêu cầu nạp tiền.</h1><p class="page-subtitle">Đối chiếu số tiền và mã chuyển khoản trước khi xác nhận. Một khoản nạp chỉ được ghi nhận một lần.</p></header>
  <%@ include file="navigation.jspf" %>
  <div class="admin-toolbar"><button class="btn btn-ghost" type="button" data-admin-refresh>Làm mới</button><span class="muted">Yêu cầu chờ quá 24 giờ được xóa khỏi danh sách.</span></div>
  <section class="surface admin-card"><div class="table-wrap" id="admin-topups-results" aria-live="polite"><p class="muted">Đang tải yêu cầu…</p></div></section>
  <dialog class="modal" id="admin-topup-confirm"><div class="modal-head"><h2>Xác nhận tiền đã nhận</h2><button class="close-button" type="button" data-close-dialog aria-label="Đóng">×</button></div><form class="modal-body" id="admin-topup-form"><p data-topup-summary></p><p class="field-help">Chỉ xác nhận khi tài khoản ngân hàng đã nhận đúng khoản chuyển này.</p><label class="admin-checkbox"><input type="checkbox" name="confirmed" required> Tôi đã đối chiếu tiền thực nhận và mã nội dung.</label><div class="modal-actions"><button class="btn btn-ghost" type="button" data-close-dialog>Quay lại</button><button class="btn btn-primary" type="submit">Xác nhận nạp</button></div><p class="error-note" data-form-error role="alert" hidden></p></form></dialog>
</main>
<%@ include file="../fragments/footer.jspf" %>
