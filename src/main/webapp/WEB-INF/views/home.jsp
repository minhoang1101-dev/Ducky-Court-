<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<main class="page container home-page" id="main-content" data-page="home">
  <div class="page-kicker">
    <p class="eyebrow">KHÔNG GIAN CHO NHỮNG TRẬN CẦU HAY</p>
    <button class="demo-chip" data-action="open-demo"><span class="chip-dot"></span><span data-mode-label>Bản trải nghiệm</span></button>
  </div>
  <section class="home-hero">
    <div class="hero-copy">
      <p class="eyebrow"><span class="chip-dot"></span>ĐẶT SÂN DỄ DÀNG · CHƠI HẾT MÌNH</p>
      <h1 data-home-greeting>Hẹn nhau<br>trên sân.</h1>
      <p>Một chiếc lịch trống, một nhóm bạn thân.<br>Chọn giờ bạn thích, phần còn lại để Ducky lo.</p>
      <a class="btn btn-lime" data-route="schedule" href="${pageContext.request.contextPath}/schedule">Đặt sân ngay</a>
    </div>
    <div class="hero-art" aria-hidden="true">
      <span class="hero-stamp">LESS<br>SCROLL<br><strong>MORE</strong><br>BADMINTON</span>
      <img src="${pageContext.request.contextPath}/assets/images/court.svg" alt="" width="480" height="450">
      <div class="court-caption">
        <span class="chip-dot"></span>
        <div>
          <strong>Sân đã sẵn sàng.</strong>
          <span>Chỉ còn chờ bạn và đồng đội.</span>
        </div>
      </div>
    </div>
  </section>
  <div class="home-facts">
    <span><svg class="icon"><use href="#icon-clock"/></svg>Mở cửa <strong>06:00–21:00</strong></span>
    <span><svg class="icon"><use href="#icon-court"/></svg><strong data-court-count>—</strong> sân trong nhà <small data-demo-only hidden>minh họa</small></span>
    <span><strong data-home-price>—</strong> / giờ <small data-demo-only hidden>giá mẫu</small></span>
  </div>
  <section class="home-discovery">
    <div class="home-suggestions">
      <div class="section-heading">
        <div>
          <p class="eyebrow">HẸN HÔM NAY, RA SÂN NGÀY MAI</p>
          <h2>Sân trống, tiếp hứng.</h2>
        </div>
        <a class="text-link" data-route="schedule" href="${pageContext.request.contextPath}/schedule">Xem toàn bộ lịch</a>
      </div>
      <div class="suggestion-grid" data-home-suggestions>
        <div class="surface suggestion-placeholder">Đang tải lịch sân…</div>
      </div>
    </div>
    <aside class="next-booking surface" data-next-booking></aside>
  </section>
  <section class="home-benefits" aria-label="Cách Ducky hoạt động">
    <div>
      <svg class="icon"><use href="#icon-shield"/></svg>
      <div>
        <strong>Thanh toán bằng số dư.</strong>
        <p>Nhanh gọn sau khi khoản nạp được xác nhận.</p>
      </div>
    </div>
    <div>
      <svg class="icon"><use href="#icon-calendar"/></svg>
      <div>
        <strong>Cuộc hẹn luôn ở đó.</strong>
        <p>Lịch sử và vé của bạn trong cùng một nơi.</p>
      </div>
    </div>
    <div>
      <svg class="icon"><use href="#icon-court"/></svg>
      <div>
        <strong>Chọn giờ của riêng bạn.</strong>
        <p>Một hoặc nhiều giờ liên tiếp, cùng đồng đội.</p>
      </div>
    </div>
  </section>
</main>
<%@ include file="fragments/footer.jspf" %>
