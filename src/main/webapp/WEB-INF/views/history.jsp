<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<main id="main-content" class="page container" data-page="history">
  <aside class="history-pending-reminder" id="history-pending-reminder" hidden aria-label="Lượt giữ sân đang chờ thanh toán">
    <p>
      ◷
      <span id="history-pending-text">
      </span>
      · Còn
      <strong id="history-pending-countdown">
      </strong>
    </p>
    <button class="btn btn-ghost btn-small" type="button" data-action="history-continue">
      Tiếp tục thanh toán
      <span aria-hidden="true">
        →
      </span>
    </button>
  </aside>
  <header class="booking-page-intro history-page-intro">
    <div>
      <p class="eyebrow">
        NHỮNG CUỘC HẸN TRÊN SÂN
      </p>
      <h1>
        Lịch sử đặt sân.
      </h1>
      <p class="muted">
        Mọi lượt đặt, thời gian thanh toán và vé QR của bạn ở đây.
      </p>
    </div>
    <dl class="history-summary">
      <div>
        <dd id="history-paid-count">
          —
        </dd>
        <dt>
          Lượt đã đặt
        </dt>
      </div>
      <div>
        <dd id="history-hours-count">
          —
        </dd>
        <dt>
          Giờ trên sân
        </dt>
      </div>
    </dl>
  </header>
  <div class="history-toolbar">
    <div class="segmented history-filters" role="group" aria-label="Lọc trạng thái đặt sân">
      <button type="button" class="is-active" data-history-filter="ALL" aria-pressed="true">
        Tất cả
        <span data-history-count="ALL">
          0
        </span>
      </button>
      <button type="button" data-history-filter="PAID" aria-pressed="false">
        Đã đặt
        <span data-history-count="PAID">
          0
        </span>
      </button>
      <button type="button" data-history-filter="PENDING" aria-pressed="false">
        Đang xử lí
        <span data-history-count="PENDING">
          0
        </span>
      </button>
      <button type="button" data-history-filter="CANCELLED" aria-pressed="false">
        Đã hủy
        <span data-history-count="CANCELLED">
          0
        </span>
      </button>
    </div>
    <label class="history-search">
      <span aria-hidden="true">
        ⌕
      </span>
      <span class="sr-only">
        Tìm mã đặt sân hoặc tên sân
      </span>
      <input class="field-input" id="history-search" type="search" placeholder="Tìm mã đặt sân, tên sân…" autocomplete="off">
    </label>
  </div>
  <section class="history-list" id="history-list" aria-label="Danh sách lượt đặt" aria-busy="true">
    <div class="surface empty-state">
      <p class="muted">
        Đang tải lịch sử đặt sân…
      </p>
    </div>
  </section>
  <p class="history-expiry-note muted">
    Booking đang xử lí sẽ tự hủy khi hết 5 phút. Thời gian giữ sân không được gia hạn.
  </p>
</main>
<%@ include file="fragments/footer.jspf" %>
