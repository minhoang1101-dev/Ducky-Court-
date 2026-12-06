# Ánh xạ màn hình tới backend

Theo Ducky_Court_Frontend_Scenes.docx; một scene là một trạng thái giao diện, không nhất thiết là một JSP riêng.

| Scene | View/JS | API chính |
|---|---|---|
| UI01–03 | home.jsp, app.js | account, config, schedule, bookings |
| UI04–09 | auth/login, register, verify-email; auth.js | auth/login, register, verification, verify-email, resend |
| Quên mật khẩu | auth/forgot-password.jsp, password-reset.js | auth/forgot-password, reset-verify, reset-password |
| UI10–13 | schedule.jsp, booking-form.jspf, schedule.js | schedule, bookings/hold |
| UI14–16 | dialogs/payment.jspf, booking.js | bookings, bookings/pay, wallet |
| UI17–18 | dialogs/ticket.jspf, ticket.js | ticket |
| UI19–24 | history.jsp, history.js | bookings; lọc/tìm dữ liệu của chính user |
| UI25–28 | wallet.jsp, wallet.js | wallet |
| UI29–33 | dialogs/topup.jspf, wallet.js | wallet/topups, wallet/topups/report |
| UI34–35 | dialogs/withdrawal.jspf, wallet.js | wallet/withdrawals |
| UI36–37 | header, dialogs/account; app.js | account, auth/logout |
| UI38–39 | dialogs/demo, demo.js | Chỉ dữ liệu demo khi cấu hình cho phép |
| UI40–43 | Cùng view User, responsive.css | Cùng API, không có backend riêng cho điện thoại |

UI32 là trạng thái tham chiếu từ tài liệu; luồng thật bỏ yêu cầu nạp hết hạn khỏi danh sách theo MD. QR nạp là VietQR từ thông tin ngân hàng; QR vé là token booking, không dùng hai loại thay cho nhau.

Admin bổ sung theo danh sách trong MD: check-in, schedule, topups, withdrawals, users. Các trang dùng CSS, font và component hiện có. Admin có camera/quét ảnh/nhập token, lịch chi tiết người đặt, đối chiếu nạp/rút và điều chỉnh ví. API dưới `/api/admin/...` bị kiểm tra role trên server.

Không đổi bố cục User để thay frontend; thay nguồn dữ liệu demo bằng API thật và bổ sung metadata/session, lỗi, trạng thái đang gửi. Hạn giữ luôn từ server, kết quả thanh toán luôn do server xác nhận. Chi tiết URL và payload xem `api-contract.md`.
