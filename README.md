# Ducky Court — bài nộp mã nguồn

Java 21 · Jakarta Servlet/JSP · JDBC · PostgreSQL/Neon · Tomcat 10.1. Không dùng Spring Boot hay ORM.

## Chức năng hiện tại

- User/Admin, đăng ký bằng email/mật khẩu, chấp nhận mọi email hợp lệ. OTP đăng ký được bật/tắt bằng EMAIL_VERIFICATION_REQUIRED; quên mật khẩu luôn cần OTP. Số điện thoại vẫn bắt buộc.
- Lịch sân 06:00–21:00, chọn ngày hôm nay đến 7 ngày tiếp theo, đặt các giờ liên tiếp, giữ chỗ 5 phút.
- Màu lịch: trắng trống; cam lịch của bạn; xanh đậm đã đặt/đang giữ của người khác; xám giờ không còn nhận đặt. Bấm ô của bạn để mở vé hoặc tiếp tục thanh toán.
- Ví User, nạp/rút có Admin đối chiếu thủ công; thanh toán sân và vé QR; lịch sử giao dịch.
- Admin xem lịch và người đặt, kiểm tra vé, duyệt nạp, xử lý rút, điều chỉnh ví có lý do.
- Không có Host, không có ví doanh thu Admin, không tự chuyển tiền ngân hàng. QR vé khác QR chuyển khoản.

## 1. Chạy bản có sẵn trên máy tác giả bằng VS Code

File → Open Folder → `D:\Finalbadmintoncourt-main\Finalbadmintoncourt-main` (thư mục có pom.xml).
Terminal → New Terminal → PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/stop.ps1
powershell -ExecutionPolicy Bypass -File scripts/start.ps1 -ConfigFile .env -Port 8088
```

Mở http://localhost:8088/badminton-booking/home. Không dùng Go Live. Sửa code thì lưu và chạy lại hai lệnh trên. Chỉ dùng `-SkipBuild` khi muốn chạy WAR cũ không đổi. Log ở `.runtime/tomcat/logs`.

## 2. Chạy từ ZIP trên máy khác

ZIP không chứa mật khẩu, .env, tài khoản riêng, công cụ Maven/Tomcat, cache hoặc database dump. Cần internet tải dependencies và một PostgreSQL/Neon đã cấu hình. ZIP không phải ứng dụng tự chạy offline.

1. Giải nén, mở thư mục có `pom.xml` trong VS Code. Cài JDK 21, đặt `JAVA_HOME` nếu không nằm trong `C:/Program Files/Java/jdk-21*`.
2. Mở PowerShell tại thư mục gốc:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/install-tools.ps1
```

3. Chỉ khi chưa có `.env`, tạo từ mẫu:

```powershell
Copy-Item .env.example .env
```

4. Điền `.env`: `DATABASE_URL` dạng `jdbc:postgresql://HOST:5432/DB?sslmode=require`, `DATABASE_USER`, `DATABASE_PASSWORD`, `DATABASE_SCHEMA=ducky_booking`. Với PostgreSQL local, cấu hình URL/SSL theo server local. Điền `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` để tạo Admin ban đầu; dùng mật khẩu riêng từ 12 đến 128 ký tự. Không gửi file này lên GitHub.
5. Khởi tạo database riêng đã chọn (không chạy để tự sửa schema cũ không tương thích):

```powershell
powershell -ExecutionPolicy Bypass -File scripts/database.ps1 -Initialize
```

6. Chạy:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/start.ps1 -ConfigFile .env -Port 8088
```

Script đọc .env, build WAR và chạy Tomcat. Đăng ký User qua web; Admin đăng nhập bằng thông tin ở bước 4. Với database trống, đây là bước tạo tài khoản, không có mật khẩu mặc định.

## 3. Cấu hình nạp/rút và dữ liệu demo

`BANK_BIN`: mã ngân hàng; `BANK_ACCOUNT`: số tài khoản; `BANK_NAME`: tên chủ tài khoản; `BANK_LABEL`: tên ngân hàng hiển thị. Máy tác giả đã cấu hình MB trong .env riêng, ZIP không mang cấu hình tài khoản đó. Chưa điền ngân hàng thì tạo yêu cầu nạp bị từ chối với thông báo cấu hình.

Chuyển khoản thật vào ngân hàng, không vào ví Admin. User bấm báo chuyển khoản không tự cộng tiền. Admin đối chiếu sao kê rồi duyệt thì cộng ví User. User thanh toán sân thì trừ ví User và ghi sổ giao dịch; chưa cộng doanh thu vào ví Admin. Rút tiền giữ số dư khả dụng; Admin chuyển khoản ngoài web trước khi xác nhận hoàn tất hoặc từ chối để giải khóa.

Để demo không chuyển tiền thật, Admin có thể dùng chức năng điều chỉnh ví, ghi rõ lý do “Nạp số dư mô phỏng để demo”. Không dùng thao tác này để khẳng định có tiền thật. Có thể tạo bộ dữ liệu mẫu trên database demo riêng bằng `scripts/seed-demo.ps1` sau khi đặt `DEMO_ACCOUNT_PASSWORD` riêng trong môi trường. Không dùng dữ liệu mẫu làm doanh thu thực.

`EMAIL_VERIFICATION_REQUIRED` điều khiển OTP đăng ký. Đặt `true` và cấu hình Brevo HTTPS hoặc SMTP để xác minh đăng ký bằng email. Quên mật khẩu luôn cần OTP, không phụ thuộc cờ này.

## 4. Kiểm thử

Bộ kiểm thử database chỉ chạy khi có `TEST_DATABASE_URL`, dùng database thử riêng. Tuyệt đối không trỏ vào Neon chứa dữ liệu vận hành. Mỗi bài tạo và xóa schema thử của nó.

```powershell
$env:TEST_DATABASE_URL='jdbc:postgresql://127.0.0.1:5432/ducky_test'
$env:TEST_DATABASE_USER='ducky_test'
$env:TEST_DATABASE_PASSWORD='MAT_KHAU_DATABASE_THU'
& .tools/apache-maven-3.9.11/bin/mvn.cmd clean verify
```

Cần JAVA_HOME/PATH trỏ JDK 21. Không có TEST_DATABASE_URL thì bài phụ thuộc database bị skipped; build thành công lúc đó không có nghĩa đã kiểm tra đầy đủ database. Kết quả rà soát bản nộp xem `docs/submission-checklist.md`.

## 5. Cấu trúc và tài liệu

- `src/main/java`: Servlet, Service, DAO, model/DTO, filter, cấu hình và tích hợp.
- `src/main/webapp`: JSP/CSS/JS, ảnh và thư viện QR kèm giấy phép.
- `database`: schema, indexes, seed sân, truy vấn kiểm tra.
- `src/test`: unit/integration tests và fixtures.
- `scripts`: cài công cụ, tạo DB, chạy/dừng và seed mẫu có chủ đích.
- `docs/viva-study-guide-vi.md`: 3-tier, OOP, luồng xử lý và 30 câu hỏi vấn đáp.
- `docs/project-explained-vi.md`: nhiệm vụ từng nhóm/file.
- `docs/architecture.md`, `api-contract.md`, `database.md`, `screen-map.md`: thiết kế/API/database/giao diện.
- `docs/submission-checklist.md`: kết quả kiểm tra và điều kiện chạy bản nộp.

Giới hạn: chưa triển khai HTTPS công khai, chưa xác nhận camera vật lý/chuyển khoản thật, chưa có đóng sân thủ công. Bộ dữ liệu đã có trên Neon không được nhúng vào ZIP. Không cam kết đáp ứng các phần báo cáo/tiêu chí chấm điểm ngoài mã nguồn chưa được đối chiếu trong lần rà soát này.

## Dọn cấu trúc cũ

Migration 007 xóa cột định danh trường học đã bỏ khỏi ứng dụng. Migration 008 dọn bảng demo cũ và ví ADMIN trống, không có giao dịch. Sao lưu trước khi áp dụng; không dùng CASCADE. Tài khoản, booking, ví USER và lịch sử giao dịch được giữ nguyên. ADMIN mới không được tạo ví. Xem database/migrations/README.md.

## Quên mật khẩu bằng OTP (USER)

- Trang: `/auth/forgot-password`, mở từ liên kết **Quên mật khẩu?** ở trang đăng nhập.
- Backend: `PasswordResetServlet → PasswordResetService → PasswordResetDao/UserDao → PostgreSQL`.
- Chỉ USER đã xác minh được nhận mã. ADMIN, email không tồn tại và tài khoản chưa xác minh đều nhận cùng thông báo chung; không sửa/xóa các tài khoản này.
- OTP gồm 6 chữ số, lưu PBKDF2 hash, hạn 10 phút, tối đa 5 lần sai. Mã mới thay mã cũ. Gửi lại cách nhau ít nhất 60 giây; tối đa 5 yêu cầu/email/giờ và 20 yêu cầu/IP/giờ. Các bucket nằm trong database nên áp dụng giữa nhiều instance.
- Sau xác minh, mã bị tiêu thụ. Quyền reset ngẫu nhiên 256-bit giữ trong session server; database chỉ lưu SHA-256, hạn 5 phút. Client không nhận quyền này và không thể dùng `verified=true` để đổi mật khẩu.
- Transaction khóa user rồi bản ghi reset, kiểm tra lại USER/verified, cập nhật PBKDF2 password hash, tăng `auth_version`, xóa quyền reset. Phiên cũ bị vô hiệu ở request kế tiếp, kể cả `/api/account`. Request đã được xử lý trước lúc đổi mật khẩu không bị hủy ngược.
- Không thay luồng ví, booking, QR hoặc phê duyệt thủ công. Không tạo ví nhận tiền cho ADMIN.

### Cài đặt / nâng cấp

1. Database hiện có: đọc preflight trong `database/migrations/006_password_reset.sql`, chọn đúng DATABASE_SCHEMA rồi chạy phần migration sau khi tự kiểm tra. **Chưa chạy script này trên Neon production**. Đây là migration bổ sung, không xóa dữ liệu nghiệp vụ. Database mới dùng `database/01_schema.sql` như bình thường.
2. Migration phải có trước khi chạy bản code mới vì UserDao đọc `auth_version`. Phiên đăng nhập từ phiên bản cũ chưa có version sẽ yêu cầu đăng nhập lại.
3. Brevo: giữ `EMAIL_PROVIDER=BREVO`, `BREVO_API_KEY`, `BREVO_FROM` trong môi trường riêng. Sender phải được xác minh tại Brevo. Không đưa khóa vào source/Git.
4. Gmail SMTP dự phòng: cấu hình `SMTP_HOST=smtp.gmail.com`, `SMTP_PORT=587`, `SMTP_STARTTLS=true`, `SMTP_SSL=false`, `SMTP_FROM`, `SMTP_USER`, `SMTP_PASSWORD` (App Password). Bật `SMTP_FALLBACK_ENABLED=true` để tự thử SMTP khi Brevo lỗi. Mặc định false, không tự sửa `.env`. Render có thể chặn SMTP; Brevo HTTPS vẫn là đường chính.
5. Email reset chạy trên hàng đợi giới hạn trong bộ nhớ để thời gian phản hồi không phụ thuộc việc địa chỉ có tài khoản. Nếu gửi thất bại, hàng đợi đầy hoặc ứng dụng restart trước lúc gửi, người dùng yêu cầu lại sau cooldown. Không cam kết giao email khi server/provider mất kết nối. Không ghi OTP/nội dung email vào log.
6. HTTP IP lấy từ `request.getRemoteAddr()`. Khi chạy sau reverse proxy, quản trị cấu hình Tomcat RemoteIpValve với **đúng dải proxy tin cậy** để nhận IP người dùng. Không tin trực tiếp X-Forwarded-For do client gửi và không dùng danh sách tin cậy `.*`. Nếu chưa cấu hình, các khách cùng proxy có thể dùng chung giới hạn 20/giờ.
7. Dùng HTTPS và `COOKIE_SECURE=true` khi triển khai online. Không cần thay khóa/mật khẩu hiện có cho thay đổi này.

### API reset

Cả ba endpoint đều POST JSON, cùng origin, có cookie session và `X-CSRF-Token`:

| Endpoint | Body | Kết quả |
| --- | --- | --- |
| `/api/auth/forgot-password` | `email` | Thông báo chung; cũng dùng để gửi lại mã |
| `/api/auth/reset-verify` | `code` | Quyền reset lưu phía server; xoay session ID/CSRF |
| `/api/auth/reset-password` | `password`, `confirmPassword` | Tiêu thụ quyền, thu hồi phiên cũ, UI chuyển về login |

### Kiểm tra thủ công trước khi đưa online

- Chạy migration trên database thử trước; kiểm tra địa chỉ/schema khớp cấu hình ứng dụng.
- Dùng USER đã xác minh và email bạn kiểm soát: yêu cầu mã, kiểm tra inbox/spam, nhập OTP rồi đổi mật khẩu. Mật khẩu cũ phải thất bại, mật khẩu mới đăng nhập được.
- Giữ một trình duyệt khác đang đăng nhập USER đó: sau reset, request ví/lịch sử phải yêu cầu đăng nhập lại.
- Thử email ADMIN, chưa đăng ký, chưa xác minh: cùng thông báo chung, không gửi OTP/reset ADMIN. ADMIN vẫn đăng nhập được bằng mật khẩu hiện tại.
- Thử mã sai 5 lần, mã hết 10 phút, gửi lại trước 60 giây, mã cũ sau resend, quyền reset quá 5 phút và replay sau thành công.
- Kiểm tra mobile/desktop, CSRF, và nếu dùng fallback thì thử trên môi trường staging với SMTP thật. Các test tự động dùng email giả lập và PostgreSQL local, không gửi Brevo thật.
