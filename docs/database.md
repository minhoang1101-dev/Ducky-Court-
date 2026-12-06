# Database PostgreSQL

Chạy schema bằng `scripts/database.ps1 -Initialize`, chọn schema riêng qua DATABASE_SCHEMA. Không cần PostgreSQL cài tại máy nếu dùng Neon. Kiểm thử cục bộ sử dụng database tách biệt.

| Bảng | Vai trò |
|---|---|
| users | Tài khoản, thông tin liên hệ, mật khẩu hash, role, xác minh, auth_version |
| email_verifications | Mã xác minh đã hash, hạn, số lần thử/gửi |
| password_resets | OTP reset đã hash và quyền reset đã hash; thời hạn, số lần thử |
| password_reset_limits | Giới hạn yêu cầu OTP theo email và IP |
| courts | Sân, mã, tên và trạng thái hoạt động |
| bookings | Chủ booking, sân/ngày/giờ/thời lượng, giá tại lúc giữ, trạng thái, hạn |
| booking_slots | Từng giờ bị chiếm; khóa chính sân/ngày/giờ chống trùng |
| wallets | Số dư tổng và số đang khóa; khả dụng = balance − reserved |
| wallet_transactions | Sổ ghi biến động tiền, mã đối chiếu và người thực hiện |
| topup_requests | Yêu cầu nạp, mã QR đối chiếu, thời điểm báo/duyệt, hạn |
| withdrawal_requests | Yêu cầu rút, thông tin nhận, trạng thái và xử lý Admin |
| tickets | Token ngẫu nhiên duy nhất gắn với booking đã trả tiền, lịch sử đếm lần kiểm tra |

`users` có nhiều booking, yêu cầu nạp/rút và giao dịch ví; mỗi USER có một ví, ADMIN không có ví. Court có nhiều booking. Booking có nhiều booking_slots và tối đa một ticket. Khi hết hạn, giữ booking CANCELLED để xem lịch sử nhưng xóa booking_slots để giờ trở lại trống.

Tiền VND nguyên được lưu BIGINT; Java kiểm tra số tiền nguyên/chính xác qua BigDecimal khi parse. Ràng buộc đảm bảo `0 <= reserved <= balance`, số giờ hợp lệ và tổng tiền bằng đơn giá nhân thời lượng. Giá được lấy từ cấu hình, không lấy tổng tiền client gửi lên.

Yêu cầu nạp PENDING hết 24h bị xóa theo cấu trúc MD mới nhất. PROCESSED và sổ tiền không bị job này xóa. Khoản ngân hàng tới muộn cần Admin đối chiếu riêng, không tự suy ra là một lần nạp mới.

Các script `01_schema.sql`, `02_indexes.sql`, `03_seed.sql`, `04_verify.sql` cung cấp bảng, chỉ mục và truy vấn kiểm tra. `03_seed.sql` không cài mật khẩu Admin mẫu. Sân được khởi tạo từ COURT_COUNT khi ứng dụng chạy; Admin từ cấu hình riêng. Schema hiện hữu khác phiên bản cần migration riêng, không tự sửa cấu trúc khi startup.
