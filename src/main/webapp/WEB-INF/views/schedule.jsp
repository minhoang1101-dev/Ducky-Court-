<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="fragments/header.jspf" %>
<main id="main-content" class="page container" data-page="schedule">
  <header class="booking-page-intro">
    <div>
      <p class="eyebrow">
        CHỌN GIỜ CỦA BẠN
      </p>
      <h1>
        Ra sân theo cách bạn muốn.
      </h1>
      <p class="muted">
        Chọn sân trống, giữ chỗ 5 phút và thanh toán bằng số dư.
        Ô đã đóng là khung giờ đã qua hoặc còn dưới 5 phút trước giờ bắt đầu.
      </p>
    </div>
    <p class="schedule-meta" id="schedule-meta">
      06:00 – 21:00
    </p>
  </header>
  <div class="schedule-layout">
    <section class="surface schedule-card" aria-label="Lịch sân công khai">
      <div class="schedule-calendar">
        <div class="schedule-calendar-heading">
          <h2 id="schedule-month">
            Lịch sân
          </h2>
          <div class="schedule-day-controls">
            <button class="btn btn-ghost btn-small" type="button" data-action="schedule-step" data-step="-1" aria-label="Ngày trước">
              ‹
            </button>
            <button class="btn btn-ghost btn-small" type="button" data-action="schedule-today">
              Hôm nay
            </button>
            <button class="btn btn-ghost btn-small" type="button" data-action="schedule-step" data-step="1" aria-label="Ngày tiếp theo">
              ›
            </button>
          </div>
        </div>
        <div class="schedule-days" id="schedule-days" role="group" aria-label="Chọn ngày chơi">
        </div>
      </div>
      <div class="schedule-tools">
        <div class="schedule-legend" aria-label="Chú giải trạng thái sân">
          <span><i class="legend-square legend-free" aria-hidden="true"></i>Trống</span>
          <span><i class="legend-square legend-own" aria-hidden="true"></i>Lịch của bạn</span>
          <span><i class="legend-square legend-paid" aria-hidden="true"></i>Đã đặt</span>
          <span><i class="legend-square legend-closed" aria-hidden="true"></i>Đã đóng</span>
        </div>
        <label class="schedule-daypart-label">
          <span class="sr-only">
            Lọc lịch theo buổi
          </span>
          <select class="field-input" id="schedule-daypart" aria-label="Lọc lịch theo buổi">
            <option value="all">
              Cả ngày
            </option>
            <option value="morning">
              Buổi sáng
            </option>
            <option value="afternoon">
              Buổi chiều
            </option>
            <option value="evening">
              Buổi tối
            </option>
          </select>
        </label>
      </div>
      <div class="schedule-scroll" tabindex="0" aria-label="Bảng giờ chơi; cuộn để xem thêm">
        <table class="schedule-grid" aria-describedby="schedule-privacy">
          <caption class="sr-only">
            Lịch sân, mỗi ô tương ứng một giờ chơi
          </caption>
          <thead id="schedule-head">
          </thead>
          <tbody id="schedule-body">
            <tr>
              <td class="schedule-loading">
                Đang tải lịch sân…
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div class="schedule-card-footer">
        <span id="schedule-privacy">
          ◇ Thông tin người đặt được bảo mật
        </span>
        <span>
          1 ô = 1 giờ chơi
        </span>
      </div>
    </section>
    <aside class="schedule-aside" aria-label="Thông tin lượt đặt">
      <%@ include file="fragments/booking-form.jspf" %>
      <div class="schedule-tip info-note">
        <span aria-hidden="true">
          ⓘ
        </span>
        <div>
          <strong>
            Đặt nhiều giờ? Dễ thôi.
          </strong>
          <p>
            Chọn thời lượng trong form. Các khung giờ cần liên tiếp trên cùng một sân.
          </p>
        </div>
      </div>
    </aside>
  </div>
  <p class="schedule-demo-note muted" data-demo-only hidden>
    ⓘ 4 sân và giá 60.000 đ/giờ là dữ liệu minh họa của bản trải nghiệm.
  </p>
</main>
<%@ include file="fragments/footer.jspf" %>
