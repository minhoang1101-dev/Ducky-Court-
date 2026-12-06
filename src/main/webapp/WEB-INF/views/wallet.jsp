<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<main class="page container wallet-page" data-page="wallet">
  <section class="wallet-intro" aria-labelledby="wallet-title">
    <div>
      <p class="eyebrow">Sẵn sàng cho trận cầu tiếp theo</p>
      <h1 id="wallet-title">Ví của bạn.</h1>
      <p class="muted">Nạp trước một chút. Ra sân bất cứ khi nào bạn muốn.</p>
    </div>
    <span class="wallet-context muted" data-wallet-context>Chỉ bạn có thể xem ví của mình</span>
  </section>

  <section class="wallet-overview" aria-label="Số dư ví">
    <div class="wallet-balance-card">
      <p class="wallet-balance-label"><span aria-hidden="true">▣</span> Số dư khả dụng</p>
      <p class="wallet-balance-value" data-wallet-value="available">—</p>
      <p class="wallet-balance-help">Dùng để thanh toán lượt đặt sân của bạn</p>
      <div class="wallet-card-actions">
        <button class="btn btn-lime" type="button" data-wallet-action="topup"><span aria-hidden="true">＋</span> Nạp tiền</button>
        <button class="btn wallet-withdraw-button" type="button" data-wallet-action="withdrawal"><span aria-hidden="true">↗</span> Rút tiền</button>
      </div>
    </div>
    <div class="wallet-balance-details">
      <div class="wallet-stat">
        <span class="wallet-stat-label"><span class="wallet-stat-icon" aria-hidden="true">▣</span> Tổng số dư</span>
        <strong data-wallet-value="balance">—</strong>
      </div>
      <div class="wallet-stat">
        <span class="wallet-stat-label"><span class="wallet-stat-icon" aria-hidden="true">♙</span> Đang khóa để rút</span>
        <strong data-wallet-value="reserved">—</strong>
      </div>
      <p class="wallet-balance-note"><span aria-hidden="true">◇</span> Tiền nạp sẽ vào ví sau khi Admin xác nhận. Tiền đang chờ rút được giữ riêng và không dùng để đặt sân.</p>
    </div>
  </section>

  <section class="wallet-activity" aria-labelledby="wallet-activity-title">
    <div class="wallet-section-heading">
      <h2 id="wallet-activity-title">Hoạt động của ví</h2>
      <span class="muted">Chỉ bạn có thể xem ví của mình</span>
    </div>
    <div class="segmented wallet-tabs" role="tablist" aria-label="Hoạt động của ví">
      <button type="button" id="wallet-tab-transactions" role="tab" aria-selected="true" aria-controls="wallet-activity-panel" data-wallet-tab="transactions">Giao dịch</button>
      <button type="button" id="wallet-tab-topups" role="tab" aria-selected="false" aria-controls="wallet-activity-panel" tabindex="-1" data-wallet-tab="topups">Yêu cầu nạp</button>
      <button type="button" id="wallet-tab-withdrawals" role="tab" aria-selected="false" aria-controls="wallet-activity-panel" tabindex="-1" data-wallet-tab="withdrawals">Yêu cầu rút</button>
    </div>
    <div id="wallet-activity-panel" role="tabpanel" aria-labelledby="wallet-tab-transactions" tabindex="0" aria-live="polite">
      <div class="surface empty-state">Đang tải hoạt động ví…</div>
    </div>
    <div class="wallet-table-footnote muted"><span>Giữ lại lịch sử để bạn luôn dễ dàng đối chiếu.</span><span>Số dư khả dụng = tổng số dư − tiền đang khóa</span></div>
  </section>
</main>
<%@ include file="fragments/footer.jspf" %>
