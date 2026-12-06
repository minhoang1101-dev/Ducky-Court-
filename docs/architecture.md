# Kiến trúc Ducky Court

Ứng dụng Java21 đóng gói WAR, chạy trên Tomcat10.1. Servlet/JSP và JavaScript tạo tầng Presentation; Service xử lý nghiệp vụ; DAO dùng JDBC truy cập PostgreSQL. Không Spring Boot, không ORM. Model/DTO không phải tầng thứ tư.

## Luồng request

Browser gọi `/api/...` qua `assets/js/api.js` với cookie session. Request đi qua EncodingFilter → ErrorFilter → AuthenticationFilter → AdminFilter → CsrfFilter → Servlet. Servlet đọc JSON, lấy ID từ session và gọi Service. Service kiểm tra dữ liệu/quyền sở hữu, mở transaction qua JdbcTransactionManager và gọi DAO. DAO chỉ chạy SQL tham số hóa trên Connection được truyền. Kết quả JSON có `success`, `data`; lỗi có `code`, `message`. Không trả SQL hoặc password hash cho trình duyệt.

Trang JSP nằm trong `WEB-INF/views`, truy cập qua Servlet. Giao diện giữ các scene User đã có; Admin có năm trang tương ứng cấu trúc MD. Context path và CSRF token do JSP cung cấp. Giao diện demo chỉ bật bằng cấu hình phía server, không dùng localStorage để xác thực production.

## Giao dịch quan trọng

- Giữ sân: xác thực ngày/giờ, khóa sân, dọn lượt hết hạn, kiểm tra từng giờ, ghi booking và booking_slots cùng transaction. Khóa chính trên sân/ngày/giờ ngăn chiếm chỗ trùng.
- Thanh toán: khóa booking rồi ví, kiểm tra hạn và số dư khả dụng, trừ ví, ghi sổ, đổi PAID và tạo ticket cùng transaction. Gọi lại booking PAID trả kết quả cũ.
- Duyệt nạp: Admin khóa yêu cầu, kiểm tra trạng thái/hạn rồi khóa ví. Cộng tiền, ghi sổ và cập nhật PROCESSED cùng transaction; duyệt lại không cộng lần hai.
- Rút tiền: khóa ví để tăng reserved khi tạo yêu cầu; hoàn tất trừ cả balance và reserved; từ chối chỉ giảm reserved. Các thao tác Admin có người thực hiện và lý do.
- Đồng hồ 5 phút là thời gian server lưu; JavaScript chỉ hiển thị. Job dọn định kỳ hỗ trợ, còn request phải kiểm tra hạn ngay cả khi job chưa chạy.

## Quên mật khẩu

PasswordResetServlet gọi PasswordResetService và PasswordResetDao. Chỉ USER đã xác minh được nhận OTP. OTP tách khỏi đăng ký, lưu hash, hạn 10 phút, tối đa 5 lần sai. Giới hạn gửi lưu trong database. Xác minh tạo quyền reset ngắn hạn trong session server; đổi mật khẩu tăng users.auth_version để thu hồi phiên cũ. Brevo HTTPS là kênh email chính, SMTP dự phòng tùy cấu hình.

## Cấu hình và phạm vi

Thông tin DB/SMTP/ngân hàng là biến môi trường. DatabaseSetup là lệnh khởi tạo rõ ràng; startup không chạy DDL. Application context khởi tạo service, seed sân từ cấu hình và tạo Admin khi cung cấp tài khoản ban đầu. Neon sử dụng JDBC SSL, schema riêng tránh trộn project cũ.

Chỉ USER và ADMIN. Không Host, không hủy/hoàn booking đã thanh toán, không tự động xác nhận chuyển khoản ngân hàng, không quản lý nhiều chi nhánh. Xem README để cấu hình thực tế.
