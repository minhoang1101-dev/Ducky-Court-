# Kiểm tra bản nộp — 06/12/2026

## Phạm vi

Java 21, Jakarta Servlet/JSP, JDBC, PostgreSQL, Tomcat 10.1; không Spring Boot/ORM. Đăng ký/xác minh, đăng nhập, reset mật khẩu bằng OTP cho USER, lịch/đặt sân, ví, nạp/rút thủ công, vé QR và quản trị.

## Kiểm tra

- Maven/JDK 21 clean verify: 52 tests, 0 failures, 0 errors, 0 skipped, với PostgreSQL local riêng.
- Kiểm tra thêm QR PNG 384x384 và giải mã đúng token sau gộp code tạo QR.
- 18 file JavaScript qua kiểm tra cú pháp; script PowerShell parse thành công.
- 42 include JSP và 25 tham chiếu asset tĩnh không bị gãy; package Java và XML hợp lệ.
- Không kiểm tra lại giao diện bằng trình duyệt hoặc gửi Brevo thật trong lượt dọn source này.

## Đã dọn

Bỏ hai lớp job không sử dụng, hai resource cấu hình không được nạp, metadata demo/ảnh minh họa không được dùng và hai danh sách file thay đổi đã lỗi thời. Gộp code QR, bỏ log debug SQL chi tiết. Tài liệu báo cáo, presentation, ảnh/log/script tạm và tài liệu lịch sử được chuyển ra ngoài thư mục project.

## Thành phần bản nộp

Source, test, SQL/migration, tài liệu hiện hành, scripts, pom.xml, Dockerfile và cấu hình mẫu. Không chứa .env thật, .git, .runtime, .tools, target, backup, database dump hoặc tài khoản riêng. Giữ license của thư viện QR và các migration cần cho nâng cấp database.

## Chạy trên máy khác

Cần JDK 21, Maven/Tomcat (scripts/install-tools.ps1), PostgreSQL/Neon riêng và cấu hình theo README. Không phải ZIP chạy offline ngay. Điền Brevo để kiểm thử nhận OTP thật; hệ thống không tự chuyển tiền ngân hàng. Dữ liệu vận hành Neon không nằm trong ZIP.
