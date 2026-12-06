<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container admin-page" data-page="admin" data-admin="schedule">
  <header class="page-heading"><p class="eyebrow">Quản trị Ducky Court</p><h1 class="page-title">Lịch sân.</h1><p class="page-subtitle">Xem khung giờ và thông tin người đặt dành riêng cho Admin.</p></header>
  <%@ include file="navigation.jspf" %>
  <form id="admin-schedule-form" class="admin-toolbar"><label class="field">Ngày chơi<input class="field-input" name="date" type="date" required></label><button class="btn btn-primary" type="submit">Xem lịch</button></form>
  <section class="surface admin-card"><div class="table-wrap" id="admin-schedule-results" aria-live="polite"><p class="muted">Đang tải lịch…</p></div></section>
</main>
<%@ include file="../fragments/footer.jspf" %>
