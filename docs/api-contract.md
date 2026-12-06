# Giao tiếp HTTP của Ducky Court

Ứng dụng Java Servlet/JSP, không dùng Spring Boot. Các đường dẫn dưới đây tính từ context path khi triển khai WAR, ví dụ `/badminton-booking`. JavaScript lấy context path từ thẻ `meta[name="ducky-base"]` trong JSP.

## 1. Quy ước chung

- GET dùng query string. POST gửi `Content-Type: application/json` và một JSON object (tối đa 64 KiB).
- Trình duyệt gửi cookie phiên cùng request (`credentials: same-origin`). Không nhận `userId` từ frontend cho thao tác của User; controller lấy ID từ phiên đăng nhập.
- Mọi POST, kể cả đăng nhập và đăng ký, gửi header `X-CSRF-Token`. Lấy token ban đầu từ `meta[name="csrf-token"]`, hoặc GET `/api/account`. Sau mỗi response, adapter cập nhật token từ header `X-CSRF-Token` nếu có.
- Đăng nhập và xác minh thành công đổi session ID và token CSRF. Đăng xuất hủy phiên cũ. Cookie phiên là HttpOnly, SameSite=Lax; bật `COOKIE_SECURE=true` khi chạy HTTPS.
- Envelope thành công: `{ "success": true, "data": ..., "serverNow": "ISO-8601 UTC" }`. `data` có thể là object, array hoặc `null`; guest `/api/account` trả `data: null`.
- Envelope lỗi: `{ "success": false, "data": null, "code": "...", "message": "Thông báo tiếng Việt", "serverNow": "..." }`.
- Lỗi: 400 dữ liệu/quy tắc không hợp lệ; 401 chưa đăng nhập; 403 thiếu quyền/CSRF; 404 không tìm thấy bản ghi thuộc quyền; 405 sai phương thức; 409 xung đột; 413 request quá lớn; 415 sai content type; 503 thiếu cấu hình/dịch vụ chưa sẵn sàng. Lỗi nội bộ không trả SQL, mật khẩu hay stack trace.
- Tiền là số nguyên VND; ngày chơi `yyyy-MM-dd`; thời điểm là ISO-8601. Giờ và quy tắc ngày theo `Asia/Ho_Chi_Minh`.
- `requestKey` là chuỗi UUID được tạo cho một thao tác mới. Giữ nguyên key khi thử lại cùng thao tác; tạo key mới khi người dùng chủ động tạo một yêu cầu khác. Dùng cho giữ sân, tạo nạp/rút và điều chỉnh Admin. Pay/approve/complete/reject dùng ID bản ghi và trạng thái để tránh ghi tiền lặp.

## 2. Trang JSP

| GET | JSP trong `WEB-INF/views` | Quyền |
|---|---|---|
| `/home` | `home.jsp` | Công khai |
| `/schedule` | `schedule.jsp` | Công khai |
| `/auth/login` | `auth/login.jsp` | Công khai |
| `/auth/register` | `auth/register.jsp` | Công khai |
| `/auth/verify-email` | `auth/verify-email.jsp` | Công khai, xác minh dùng yêu cầu trong phiên |
| `/bookings/history` | `history.jsp` | Đã đăng nhập |
| `/wallet` | `wallet.jsp` | Đã đăng nhập |
| `/admin/check-in` | `admin/check-in.jsp` | ADMIN |
| `/admin/schedule` | `admin/schedule.jsp` | ADMIN |
| `/admin/topups` | `admin/topups.jsp` | ADMIN |
| `/admin/withdrawals` | `admin/withdrawals.jsp` | ADMIN |
| `/admin/users` | `admin/users.jsp` | ADMIN |

JSP không truy vấn database. Hộp thoại/scene lỗi dùng lại trang và fragment, không tương ứng một Servlet mới cho mỗi scene. Trang riêng tư khi chưa đăng nhập chuyển hướng 303 tới trang đăng nhập; API riêng tư trả JSON 401.

## 3. Tài khoản và cấu hình

Từ 04/12/2026: đăng ký email/mật khẩu chấp nhận mọi domain hợp lệ; `emailVerificationRequired=false`. POST register trả User đã kích hoạt và tạo session đăng nhập; không gửi SMTP hay tạo OTP. Khi bật EMAIL_VERIFICATION_REQUIRED=true, API trở về luồng đăng ký chờ xác minh. Số điện thoại, kiểm tra trùng email và hash mật khẩu được giữ.

| Phương thức / đường dẫn | Dữ liệu gửi | `data` thành công |
|---|---|---|
| GET `/api/account` | Không | User đang đăng nhập hoặc `null` |
| GET `/api/config` | Không | Cấu hình công khai: giờ hoạt động, giá, danh sách sân, domain email, chế độ demo |
| POST `/api/auth/register` | `fullName, email, phone, password` | Yêu cầu xác minh; controller giữ ID trong session |
| GET `/api/auth/verification` | Không | Yêu cầu xác minh trong session hoặc `null` |
| POST `/api/auth/verify-email` | `code` | User đã xác minh, tự đăng nhập |
| POST `/api/auth/resend` | `{}` | Thông tin yêu cầu sau gửi lại mã |
| POST `/api/auth/login` | `email, password` | User đã đăng nhập |
| POST `/api/auth/logout` | `{}` | `null` |

User công khai gồm `id, fullName, displayName, email, phone, verified, role`; không có password hash. Mã xác minh và mật khẩu không được trả về client. Giới hạn thử/gửi lại được kiểm tra tại Service, không chỉ đếm trên giao diện.

Nếu POST đăng nhập có mật khẩu đúng nhưng tài khoản chưa xác minh, response thành công có `data: {verificationRequired: true}` thay vì User. Server chỉ khôi phục `registrationId` trong session, không tạo phiên đăng nhập User. Frontend chuyển sang trang OTP; người dùng có thể dùng mã còn hạn hoặc gửi lại theo giới hạn hiện có. Luồng này xử lý trường hợp mất cookie/phiên sau khi đăng ký mà không tạo tài khoản trùng hoặc bỏ qua OTP.

### Quên mật khẩu (chỉ USER đã xác minh)

| Phương thức / đường dẫn | Dữ liệu gửi | Kết quả |
|---|---|---|
| POST `/api/auth/forgot-password` | `email` | Thông báo chung; cũng dùng để gửi lại |
| POST `/api/auth/reset-verify` | `code` | Quyền reset giữ trong session server, không trả token cho client |
| POST `/api/auth/reset-password` | `password, confirmPassword` | Đổi mật khẩu và thu hồi phiên cũ |

ADMIN, email chưa tồn tại và chưa xác minh nhận cùng thông báo chung khi yêu cầu OTP. Các endpoint vẫn cần CSRF và session cookie. Chi tiết thời hạn/giới hạn xem README.

## 4. Lịch, booking và vé

| Phương thức / đường dẫn | Dữ liệu gửi | Kết quả |
|---|---|---|
| GET `/api/schedule` | `date` | `{date, courts, slots, serverNow}`; không có danh tính người đặt |
| POST `/api/bookings/hold` | `courtId, playDate, startHour, duration, requestKey` | Booking mới giữ 5 phút |
| POST `/api/bookings/pay` | `id` | Booking PAID; trừ ví và phát hành vé cùng transaction |
| GET `/api/bookings` | Tùy chọn `status`, `q` | Array booking của tài khoản hiện tại |
| GET `/api/bookings/detail` | `id` | Một booking thuộc tài khoản hiện tại |
| GET `/api/ticket` | `id` là booking ID | Thông tin vé của booking đã thanh toán |
| GET `/api/ticket/qr` | `id` | Ảnh PNG mã QR; không dùng JSON envelope |
| GET `/api/ticket/download` | `id` | PNG tải về; không dùng JSON envelope |

Court có `id, code, name`. Slot công khai có `courtId, startHour, status` (FREE/PENDING/PAID). Booking dùng các trường `id, publicId, accountId, courtId, courtName, playDate, startHour, duration, total, hourlyPrice, status, fullName, createdAt, expiresAt, paidAt` cùng lý do hủy nếu có. Vé bổ sung `code, token`.

Chọn nhiều giờ liên tiếp cùng sân và cùng ngày. Giá, hạn giữ, số dư và quyền sở hữu được quyết định ở server. Quá hạn không thể trả tiền dù giao diện vẫn đang hiện nút. Không có API cho User hủy booking đã thanh toán.

## 5. Ví của User

| Phương thức / đường dẫn | Dữ liệu gửi | Kết quả |
|---|---|---|
| GET `/api/wallet` | Không | `{balance, reserved, available, transactions, topups, withdrawals}` |
| GET `/api/wallet/topups` | Không | Yêu cầu nạp của chính tài khoản |
| POST `/api/wallet/topups` | `amount, requestKey` | Yêu cầu nạp, mã đối chiếu, thông tin QR khi đã cấu hình |
| POST `/api/wallet/topups/report` | `id` | Ghi thời điểm báo đã chuyển; chưa cộng ví |
| GET `/api/wallet/withdrawals` | Không | Yêu cầu rút của chính tài khoản |
| POST `/api/wallet/withdrawals` | `amount, bankCode, accountNumber, accountName, requestKey` | Yêu cầu rút PENDING, đồng thời khóa tiền |

`available = balance - reserved`. Trạng thái nạp PENDING/PROCESSED. Yêu cầu nạp PENDING quá 24 giờ bị xóa theo tài liệu cấu trúc mới. Trạng thái rút PENDING/COMPLETED/REJECTED. Các lần retry cùng giao dịch không được ghi tiền hai lần.

## 6. API Admin

Mọi route dưới đây yêu cầu phiên có role ADMIN; quyền được xác minh từ dữ liệu tài khoản phía server.

| Phương thức / đường dẫn | Dữ liệu gửi | Kết quả |
|---|---|---|
| GET `/api/admin/schedule` | `date` | Lịch quản trị kèm thông tin người đặt |
| GET `/api/admin/topups` | Không | Danh sách yêu cầu nạp |
| POST `/api/admin/topups/approve` | `id` | Duyệt khoản đã đối chiếu thực nhận; cộng ví đúng một lần |
| GET `/api/admin/withdrawals` | Không | Danh sách yêu cầu rút |
| POST `/api/admin/withdrawals/complete` | `id`, tùy chọn `reason` | Xác nhận đã chuyển tiền; trừ tổng số dư và tiền khóa |
| POST `/api/admin/withdrawals/reject` | `id, reason` | Từ chối, giải khóa tiền |
| GET `/api/admin/users` | `q` | Tìm tài khoản |
| GET `/api/admin/users/wallet` | `userId` | Thông tin ví tài khoản để quản trị |
| POST `/api/admin/users/adjust` | `userId, amount, reason, requestKey` | Điều chỉnh có nhật ký; amount dương để cộng, âm để trừ |
| POST `/api/admin/check-in` | `token` | Thông tin vé hợp lệ; quét lại vẫn xem được |

Nút duyệt/hoàn tất không tự kiểm tra ngân hàng. Admin phải đối chiếu giao dịch thực tế rồi mới xác nhận. Camera phía trình duyệt chỉ giải mã token; server quyết định vé có hợp lệ và người gọi có quyền hay không.

## 7. Ranh giới ba tầng

Servlet và filter xử lý HTTP/session/quyền route → Service xử lý nghiệp vụ, quyền bản ghi và transaction → DAO thực thi SQL bằng JDBC tới PostgreSQL. Controller không chạy SQL. Frontend không gọi database trực tiếp.

Các mẫu và dữ liệu demo không chứng minh giao dịch thật; chế độ live không tự chuyển sang dữ liệu giả khi backend lỗi.
