# Hướng dẫn role, từng file và kiến trúc 3 tầng

Cập nhật bản nộp 04/12/2026: đăng ký không OTP, MB cấu hình riêng, bốn màu lịch và mở lại QR từ lịch. Kết quả kiểm thử cuối xem submission-checklist.md.

Đối chiếu mã nguồn ngày 03/12/2026. Thư mục project: `D:\Finalbadmintoncourt-main\Finalbadmintoncourt-main`.

## Trạng thái

Đã có backend Servlet/JSP/JDBC, giao diện User/Admin, kết nối Neon và dữ liệu giả lập. Lần kiểm thử gần nhất: 21 bài đạt; đã kiểm tra đăng nhập, ví, lịch và vé trên Neon. SMTP, ngân hàng và camera vật lý vẫn cần cấu hình/kiểm tra thật. Không coi đây là chứng nhận sẵn sàng vận hành công khai.

## Role

| Vai trò | Quyền |
|---|---|
| Khách chưa đăng nhập | Xem trang chủ/lịch công khai, đăng ký và đăng nhập; không phải enum role lưu DB. |
| USER | Giữ/thanh toán sân; xem lịch, ví và vé của mình; yêu cầu nạp/rút. |
| ADMIN | Lịch kèm người đặt; kiểm tra vé; duyệt nạp; xử lý rút; tìm tài khoản và điều chỉnh ví có lý do. |

Không có Host ở bản hiện tại. Admin và User dùng chung `users` và `User`, phân biệt bằng `Role`; không có class Admin extends User.

## Ghép với hình 3 tầng

```mermaid
flowchart LR
 DB[(PostgreSQL trên Neon)] <--> DAO[Data Access: DAO + JDBC]
 DAO <--> S[Business: Service + validation + model]
 S <--> C[Servlet: nhận HTTP, session, JSON]
 C <--> GUI[GUI: JSP + HTML/CSS + JavaScript]
```

Theo cách chia logic trong repository: Presentation gồm JSP/JS và Servlet; Business gồm Service; Data Access gồm DAO/JDBC. Backend là phần chạy trên server, bao gồm Servlet, Service và DAO. Vì thế 3 tầng không đồng nhất hoàn toàn với frontend/backend/database. Trong hình bài tập, đặt Servlet + Service vào khối xử lý ở giữa và DAO vào khối database management bên trái. Database hình trụ là PostgreSQL; Neon Console chỉ là công cụ quản lý.

## Interface, abstract class và kế thừa

- Giao diện người dùng: JSP/CSS/JavaScript; không phải Java interface.
- `EmailSender.sendVerification(String email, String code)`: hợp đồng gửi OTP. `SmtpEmailSender implements EmailSender` là triển khai SMTP. AuthService phụ thuộc interface, test có thể truyền cách gửi giả.
- `QrCodeGenerator.png(String content)`: hợp đồng trả ảnh QR dạng byte[]. `ZxingQrCodeGenerator implements QrCodeGenerator` dùng ZXing.
- `JdbcTransactionManager.Work<T>.run(Connection c)`: functional interface để truyền lambda thao tác dữ liệu trong transaction.
- `BaseServlet` là abstract class kế thừa `HttpServlet`; các Servlet cụ thể kế thừa BaseServlet và override doGet/doPost.
- `ServiceSupport` là abstract class cho các Service; có hàm dùng chung, không khai báo abstract method bắt buộc.
- Filter của ứng dụng implements `jakarta.servlet.Filter`; listener implements `ServletContextListener`; các job implements Runnable. Đây là interface framework/JDK, không phải file do project định nghĩa.
- Nhiều Model/DTO là Java record (đối tượng dữ liệu có constructor/accessor tự sinh), không phải class entity ORM. Enum biểu diễn tập role/trạng thái hợp lệ.

## Ví dụ một chức năng đi qua 3 tầng

Chọn sân → schedule.jsp/schedule.js → api.js → POST /api/bookings/hold → các Filter → BookingServlet → BookingService → BookingValidator và DAO → PostgreSQL. Kết quả JSON quay lại để mở popup thanh toán.

Thanh toán → booking.js → POST /api/bookings/pay → BookingServlet → BookingService → khóa booking/ví → kiểm tra chủ sở hữu, hạn 5 phút, số dư → WalletDao + WalletTransactionDao + BookingDao + TicketDao → commit đồng thời. Lỗi thì rollback, không để trừ tiền mà mất vé.

Một booking 08:00, duration=2 có 2 booking_slots (8 và 9), một tổng tiền và một vé sau thanh toán. Khóa sân/ngày/giờ trong PostgreSQL ngăn đặt trùng.

## Danh mục từng file

Đường dẫn trong bảng tính từ thư mục project. Không liệt kê file sinh tự động ở target/.tools/.runtime; các thư mục đó không phải mã nguồn cần trình bày. Không đọc hoặc đưa mật khẩu .env vào tài liệu.


### Thư mục gốc

| File | Nhiệm vụ |
|---|---|
| `.env.example` | Mẫu cấu hình, không chứa mật khẩu thật. |
| `.gitignore` | Loại cấu hình riêng, runtime, công cụ và build khỏi Git. |

### .tools/apache-tomcat-10.1.61

| File | Nhiệm vụ |
|---|---|
| `README.md` | Hướng dẫn cài đặt, cấu hình, chạy và sử dụng. |

### database

| File | Nhiệm vụ |
|---|---|
| `01_schema.sql` | Tạo 10 bảng, khóa và ràng buộc dữ liệu. |
| `02_indexes.sql` | Các index phục vụ truy vấn và tính duy nhất. |
| `03_seed.sql` | Ghi chú seed; sân và Admin được khởi tạo từ cấu hình trong Java, không chứa mật khẩu mặc định. |
| `04_verify.sql` | Các truy vấn kiểm tra dữ liệu. |

### docs

| File | Nhiệm vụ |
|---|---|
| `api-contract.md` | URL, payload, quyền và dữ liệu trả về của API. |
| `architecture.md` | Kiến trúc và luồng xử lý. |
| `database.md` | Mô tả database và transaction. |
| `submission-checklist.md` | Mô tả dataset Neon và các lần thay đổi ID/hiển thị. |
| `screen-map.md` | Ánh xạ scene trong tài liệu với màn hình/API. |
| `submission-checklist.md` | Kết quả kiểm thử và giới hạn. |

### Thư mục gốc

| File | Nhiệm vụ |
|---|---|
| `pom.xml` | Maven: phiên bản Java, dependencies Servlet/JSP/JDBC/JSON/email/QR, đóng gói WAR và cấu hình test. |
| `README.md` | Hướng dẫn cài đặt, cấu hình, chạy và sử dụng. |

### scripts

| File | Nhiệm vụ |
|---|---|
| `database.ps1` | Gọi DatabaseSetup để kiểm tra hoặc khởi tạo DB. |
| `environment.ps1` | Nạp .env, tìm Java và gọi Maven. |
| `install-tools.ps1` | Tải Maven/Tomcat khi chưa có. |
| `seed-demo.ps1` | Gọi DemoDataSetup khi chủ động yêu cầu dữ liệu giả lập. |
| `start.ps1` | Build/triển khai WAR và chạy Tomcat bằng cấu hình được chọn. |
| `stop.ps1` | Dừng đúng tiến trình Tomcat của project. |

### src/main/java/com/ducky/booking/config

| File | Nhiệm vụ |
|---|---|
| `AppConfig.java` | Đọc cấu hình từ system properties, biến môi trường và application.properties. |
| `AppContext.java` | Khởi tạo và nối các Service/DAO/integration; cấp các service cho Servlet, seed sân và bootstrap Admin. |
| `DatabaseConnection.java` | Mở JDBC PostgreSQL; SSL, timeout và chọn schema trong transaction để dùng Neon pool ổn định. |

### src/main/java/com/ducky/booking/controller

| File | Nhiệm vụ |
|---|---|
| `AccountServlet.java` | API tài khoản đang đăng nhập và cấu hình công khai của ứng dụng. |

### src/main/java/com/ducky/booking/controller/admin

| File | Nhiệm vụ |
|---|---|
| `AdminCheckInServlet.java` | Mở màn hình kiểm tra vé và gọi kiểm tra token QR. |
| `AdminScheduleServlet.java` | Mở lịch quản trị, trả thông tin người đặt kèm giờ/sân. |
| `AdminTopUpServlet.java` | Danh sách và xác nhận yêu cầu nạp sau khi Admin đối chiếu tiền. |
| `AdminUserServlet.java` | Tìm tài khoản, xem ví, điều chỉnh số dư có lý do. |
| `AdminWithdrawalServlet.java` | Danh sách yêu cầu rút, hoàn tất hoặc từ chối. |

### src/main/java/com/ducky/booking/controller

| File | Nhiệm vụ |
|---|---|
| `BaseServlet.java` | Lớp abstract dùng chung: lấy session user, đọc JSON, trả JSON/lỗi, forward JSP và CSRF. |
| `BookingHistoryServlet.java` | Mở lịch sử và lấy các booking thuộc người đang đăng nhập. |
| `BookingServlet.java` | Nhận giữ sân, thanh toán và xem chi tiết booking; lấy chủ tài khoản từ session. |
| `HomeServlet.java` | Mở trang chủ home.jsp. |
| `LoginServlet.java` | Mở trang đăng nhập và nhận POST đăng nhập; tạo/đổi session sau xác thực. |
| `LogoutServlet.java` | Hủy phiên đăng nhập khi nhận yêu cầu đăng xuất. |
| `RegisterServlet.java` | Mở đăng ký, nhận thông tin sinh viên và gọi AuthService tạo yêu cầu xác minh. |
| `ScheduleServlet.java` | Mở lịch và trả lịch công khai theo ngày, không lộ người đặt. |
| `TicketServlet.java` | Trả thông tin vé và ảnh PNG QR, kiểm tra quyền qua TicketService. |
| `TopUpServlet.java` | Tạo/xem yêu cầu nạp và ghi nhận người dùng báo đã chuyển tiền. |
| `VerifyEmailServlet.java` | Mở màn hình OTP, xem yêu cầu xác minh, xác minh mã và gửi lại mã. |
| `WalletServlet.java` | Mở trang ví và trả số dư/sổ giao dịch của tài khoản. |
| `WithdrawalServlet.java` | Tạo/xem yêu cầu rút tiền của tài khoản. |

### src/main/java/com/ducky/booking/dao

| File | Nhiệm vụ |
|---|---|
| `BookingDao.java` | SQL booking, lịch sử, trạng thái thanh toán và xử lý hết hạn. |
| `BookingSlotDao.java` | SQL giữ/kiểm tra/xóa từng giờ sân; phối hợp khóa chính chống đặt trùng. |
| `CourtDao.java` | SQL danh sách sân, tạo sân cấu hình ban đầu và khóa sân khi giữ chỗ. |
| `EmailVerificationDao.java` | SQL lưu/đọc/khóa mã xác minh, lần thử và thời hạn. |
| `JdbcTransactionManager.java` | Quản lý transaction JDBC: chọn schema, commit/rollback; interface Work<T> nhận công việc cần chạy. |
| `Sql.java` | Helper PreparedStatement: gán tham số, chuyển ResultSet sang Map và thực thi SQL. |
| `TicketDao.java` | SQL tạo vé, tìm theo booking/token và tăng số lần kiểm tra. |
| `TopUpRequestDao.java` | SQL tạo/xem/khóa/duyệt yêu cầu nạp và xóa yêu cầu chờ hết hạn. |
| `UserDao.java` | SQL tài khoản, thông tin đăng nhập, xác minh, tìm kiếm; tạo ví đi kèm User. |
| `WalletDao.java` | SQL lấy/khóa ví và cập nhật balance/reserved. |
| `WalletTransactionDao.java` | SQL ghi/đọc sổ giao dịch và phát hiện thao tác đã xử lý bằng requestKey. |
| `WithdrawalRequestDao.java` | SQL yêu cầu rút và chuyển trạng thái xử lý. |

### src/main/java/com/ducky/booking/dto

| File | Nhiệm vụ |
|---|---|
| `AdminScheduleSlot.java` | DTO giờ sân dành cho Admin với thông tin đặt sân cần quản lý. |
| `ApiResponse.java` | DTO cấu trúc JSON chung: thành công, dữ liệu, mã lỗi, thông báo, giờ server. |
| `BookingForm.java` | DTO đọc thông tin lựa chọn sân/ngày/giờ/thời lượng từ request. |
| `PublicScheduleSlot.java` | DTO giờ sân công khai, không có danh tính người đặt. |
| `SessionUser.java` | DTO tài khoản an toàn cho frontend; không đưa password hash ra client. |
| `TicketDetails.java` | DTO kết hợp booking và vé để hiển thị/kiểm tra QR. |

### src/main/java/com/ducky/booking/exception

| File | Nhiệm vụ |
|---|---|
| `BusinessException.java` | Lỗi nghiệp vụ có mã/thông báo/trạng thái HTTP để client hiểu. |
| `DataAccessException.java` | Bọc lỗi SQL thành lỗi truy cập dữ liệu. |

### src/main/java/com/ducky/booking/filter

| File | Nhiệm vụ |
|---|---|
| `AdminFilter.java` | Chặn đường dẫn Admin nếu người dùng không có role ADMIN. |
| `AuthenticationFilter.java` | Nạp tài khoản từ session, bảo vệ trang/API yêu cầu đăng nhập. |
| `CsrfFilter.java` | Kiểm tra token CSRF cho các request thay đổi dữ liệu. |
| `EncodingFilter.java` | Đặt mã hóa UTF-8 cho request/response. |
| `ErrorFilter.java` | Đổi lỗi thành HTTP/JSON hoặc trang lỗi, tránh trả chi tiết nội bộ ra trình duyệt. |

### src/main/java/com/ducky/booking/integration/email

| File | Nhiệm vụ |
|---|---|
| `EmailSender.java` | Java interface: sendVerification(email,code); hợp đồng gửi mã xác minh. |
| `SmtpEmailSender.java` | Implements EmailSender, gửi email bằng SMTP và mẫu HTML. |

### src/main/java/com/ducky/booking/integration/qr

| File | Nhiệm vụ |
|---|---|
| `BankTransferQrBuilder.java` | Tạo thông tin/URL QR chuyển khoản từ cấu hình ngân hàng, không xác nhận tiền tự động. |
| `QrCodeGenerator.java` | Java interface: png(content) trả byte[] ảnh QR. |
| `ZxingQrCodeGenerator.java` | Implements QrCodeGenerator bằng thư viện ZXing. |

### src/main/java/com/ducky/booking/job

| File | Nhiệm vụ |
|---|---|

### src/main/java/com/ducky/booking/listener

| File | Nhiệm vụ |
|---|---|
| `AppLifecycleListener.java` | Implements ServletContextListener; khởi tạo ứng dụng, cookie, sân/Admin, lịch dọn mỗi 30 giây; dừng scheduler khi shutdown. |

### src/main/java/com/ducky/booking/model

| File | Nhiệm vụ |
|---|---|
| `Booking.java` | Record dữ liệu cần kiểm tra trạng thái PAID và khả năng thanh toán theo thời hạn. |
| `BookingSlot.java` | Mô hình một giờ sân bị chiếm bởi booking. |
| `Court.java` | Mô hình sân cầu lông. |
| `EmailVerification.java` | Mô hình thông tin/ràng buộc xác minh email. |

### src/main/java/com/ducky/booking/model/enums

| File | Nhiệm vụ |
|---|---|
| `BookingStatus.java` | Enum PENDING, PAID, CANCELLED. |
| `Role.java` | Enum USER và ADMIN; không có HOST trong bản hiện tại. |
| `SlotStatus.java` | Enum trạng thái giờ sân FREE, PENDING, PAID. |
| `TopUpStatus.java` | Enum PENDING, PROCESSED. |
| `WalletTransactionType.java` | Enum nạp, thanh toán, khóa/hoàn tất/giải khóa rút và điều chỉnh ví. |
| `WithdrawalStatus.java` | Enum PENDING, COMPLETED, REJECTED. |

### src/main/java/com/ducky/booking/model

| File | Nhiệm vụ |
|---|---|
| `Ticket.java` | Mô hình token vé và kiểm tra định dạng token. |
| `TopUpRequest.java` | Mô hình yêu cầu nạp tiền và trạng thái/thời hạn. |
| `User.java` | Record thông tin tài khoản, role, verified; displayName và isAdmin. Admin cũng dùng record này. |
| `Wallet.java` | Mô hình số dư, tiền khóa và số dư khả dụng. |
| `WalletTransaction.java` | Mô hình loại giao dịch và biến động balance/reserved. |
| `WithdrawalRequest.java` | Mô hình yêu cầu rút và thông tin xử lý. |

### src/main/java/com/ducky/booking/security

| File | Nhiệm vụ |
|---|---|
| `CsrfTokenManager.java` | Tạo và quản lý token chống giả mạo request trong session. |
| `PasswordHasher.java` | Băm/kiểm tra mật khẩu bằng PBKDF2-HMAC-SHA256 và salt ngẫu nhiên. |
| `SecureTokenGenerator.java` | Sinh UUID, token ngẫu nhiên và mã OTP. |

### src/main/java/com/ducky/booking/service

| File | Nhiệm vụ |
|---|---|
| `AuthService.java` | Nghiệp vụ đăng ký/đăng nhập, OTP, giới hạn gửi/thử mã và tạo Admin ban đầu. |
| `BookingService.java` | Kiểm tra giờ và chỗ trống, giữ 5 phút, thanh toán nguyên tử, lịch sử và hết hạn. |
| `ScheduleService.java` | Tổng hợp cấu hình sân và lịch User/Admin từ dữ liệu đặt sân. |
| `ServiceSupport.java` | Lớp abstract chứa hàm dùng chung: kiểm tra User/Admin, bản ghi tồn tại, quyền sở hữu và DTO an toàn. |
| `TicketService.java` | Chỉ cấp vé cho booking đã trả tiền của đúng chủ; Admin kiểm tra và ghi nhận số lần quét. |
| `TopUpService.java` | Tạo yêu cầu nạp, mã đối chiếu và QR; duyệt nạp đúng một lần, dọn hết hạn. |
| `UserService.java` | Thông tin tài khoản/session và tìm kiếm tài khoản cho Admin. |
| `WalletService.java` | Đọc ví/sổ giao dịch; Admin điều chỉnh số dư có kiểm tra, người thực hiện và lý do. |
| `WithdrawalService.java` | Khóa tiền khi yêu cầu rút; hoàn tất trừ tiền hoặc từ chối giải khóa. |

### src/main/java/com/ducky/booking/setup

| File | Nhiệm vụ |
|---|---|
| `DatabaseSetup.java` | Lệnh kiểm tra kết nối hoặc khởi tạo schema/tables/indexes rõ ràng; không tự chạy mỗi request. |
| `DemoDataSetup.java` | Lệnh tạo dataset giả lập theo yêu cầu; không tự seed mỗi lần mở website, có kiểm tra chống seed lặp. |

### src/main/java/com/ducky/booking/util

| File | Nhiệm vụ |
|---|---|
| `DateTimeUtil.java` | Xử lý thời gian/ngày theo múi giờ Việt Nam. |
| `JsonUtil.java` | Cấu hình ObjectMapper dùng đọc/ghi JSON. |
| `MoneyUtil.java` | Tiện ích kiểm tra/chuyển đổi số tiền theo đơn vị đồng. |

### src/main/java/com/ducky/booking/validation

| File | Nhiệm vụ |
|---|---|
| `BookingValidator.java` | Kiểm tra ngày trong phạm vi cho phép, giờ hoạt động và thời lượng liên tiếp. |
| `RegistrationValidator.java` | Kiểm tra tên, email hợp lệ từ mọi domain, điện thoại và mật khẩu. |
| `WalletValidator.java` | Kiểm tra số tiền và dữ liệu ngân hàng của yêu cầu ví. |

### src/main/resources

| File | Nhiệm vụ |
|---|---|
| `application.properties` | Giá trị cấu hình mặc định của ứng dụng. |

### src/main/resources/email

| File | Nhiệm vụ |
|---|---|
| `verification-email.html` | Mẫu nội dung email OTP. |

### src/main/resources

| File | Nhiệm vụ |
|---|---|

### src/main/webapp/assets/css

| File | Nhiệm vụ |
|---|---|
| `admin.css` | Style các trang quản trị. |
| `common.css` | Style/component chung. |
| `responsive.css` | Điều chỉnh bố cục theo kích thước màn hình. |
| `user.css` | Style các trang và dialog User. |

### src/main/webapp/assets/demo

| File | Nhiệm vụ |
|---|---|

### src/main/webapp/assets/images

| File | Nhiệm vụ |
|---|---|
| `court.svg` | Hình minh họa sân. |
| `favicon.svg` | Icon tab trình duyệt. |
| `logo.svg` | Logo giao diện. |

### src/main/webapp/assets/js/admin

| File | Nhiệm vụ |
|---|---|
| `check-in.js` | Admin: Đọc QR camera/ảnh hoặc mã và gọi API kiểm tra vé. |
| `common.js` | Admin: Helper API, quyền và thông báo dùng chung Admin. |
| `schedule.js` | Admin: Tải/render lịch, chọn sân/giờ và gửi giữ sân. |
| `topups.js` | Admin: Hiển thị và gửi duyệt nạp. |
| `users.js` | Admin: Tìm User, xem ví và điều chỉnh. |
| `withdrawals.js` | Admin: Gửi hoàn tất/từ chối rút. |

### src/main/webapp/assets/js

| File | Nhiệm vụ |
|---|---|
| `api.js` | Adapter fetch API, JSON, CSRF, session, giờ server và requestKey. |
| `app.js` | Khởi tạo UI/session, menu, tiện ích hiển thị và thông báo. |
| `auth.js` | Xử lý form đăng ký/đăng nhập/OTP; lỗi, trạng thái chờ và bảo vệ gửi sớm. |
| `booking.js` | Giữ/chờ thanh toán, countdown và xử lý thanh toán. |
| `demo.js` | Dữ liệu giả lập trong trình duyệt, chỉ dùng khi cấu hình demo cho phép. |
| `history.js` | Tải/render lịch sử và bộ lọc, hành động thanh toán/xem vé. |
| `schedule.js` | Tải/render lịch, chọn sân/giờ và gửi giữ sân. |
| `ticket.js` | Hiển thị/tải vé QR. |
| `wallet.js` | Nạp/rút, số dư và giao dịch trên giao diện. |

### src/main/webapp/assets/vendor

| File | Nhiệm vụ |
|---|---|
| `jsQR-LICENSE.txt` | Thư viện bên thứ ba: giấy phép sử dụng thư viện. |
| `jsQR.js` | Thư viện bên thứ ba: đọc QR từ ảnh/camera. |
| `qrcode-LICENSE.txt` | Thư viện bên thứ ba: giấy phép sử dụng thư viện. |
| `qrcode.js` | Thư viện bên thứ ba: tạo QR ở frontend. |

### src/main/webapp

| File | Nhiệm vụ |
|---|---|
| `index.jsp` | Điểm vào webapp/chuyển về trang chính. |

### src/main/webapp/WEB-INF/views/admin

| File | Nhiệm vụ |
|---|---|
| `check-in.jsp` | Admin: Trang quét ảnh/camera hoặc nhập mã vé. |
| `navigation.jspf` | Admin: Menu điều hướng quản trị. |
| `schedule.jsp` | Admin: Lịch sân, chọn ngày/giờ và trạng thái trống/giữ/đã đặt. |
| `topups.jsp` | Admin: Danh sách và duyệt yêu cầu nạp. |
| `users.jsp` | Admin: Tìm tài khoản, xem và điều chỉnh ví. |
| `withdrawals.jsp` | Admin: Danh sách, hoàn tất/từ chối rút. |

### src/main/webapp/WEB-INF/views/auth

| File | Nhiệm vụ |
|---|---|
| `login.jsp` | Form đăng nhập. |
| `register.jsp` | Form đăng ký sinh viên. |
| `verify-email.jsp` | Nhập và gửi lại OTP. |

### src/main/webapp/WEB-INF/views/errors

| File | Nhiệm vụ |
|---|---|
| `error.jsp` | Trang thông báo lỗi. |

### src/main/webapp/WEB-INF/views/fragments

| File | Nhiệm vụ |
|---|---|
| `alerts.jspf` | Khối thông báo. |
| `booking-form.jspf` | Form sân/ngày/giờ/thời lượng. |

### src/main/webapp/WEB-INF/views/fragments/dialogs

| File | Nhiệm vụ |
|---|---|
| `account.jspf` | Hộp thoại thông tin tài khoản. |
| `demo.jspf` | Hộp thoại/trạng thái demo khi được phép. |
| `payment.jspf` | Hộp thoại thanh toán và hạn giữ chỗ. |
| `ticket.jspf` | Hộp thoại vé QR. |
| `topup.jspf` | Hộp thoại yêu cầu nạp. |
| `withdrawal.jspf` | Hộp thoại yêu cầu rút. |

### src/main/webapp/WEB-INF/views/fragments

| File | Nhiệm vụ |
|---|---|
| `footer.jspf` | Chân trang và phần dùng chung cuối trang. |
| `header.jspf` | Logo, menu, tài khoản và thông tin dùng chung. |

### src/main/webapp/WEB-INF/views

| File | Nhiệm vụ |
|---|---|
| `history.jsp` | Lịch sử đặt sân, lọc/tìm và mở vé. |
| `home.jsp` | Trang chủ và lối vào các chức năng. |
| `schedule.jsp` | Lịch sân, chọn ngày/giờ và trạng thái trống/giữ/đã đặt. |
| `wallet.jsp` | Ví, số dư, giao dịch và yêu cầu nạp/rút. |

### src/main/webapp/WEB-INF

| File | Nhiệm vụ |
|---|---|
| `web.xml` | Thứ tự filter, listener, session cookie, timeout, trang lỗi và welcome page. |

### src/test/java/com/ducky/booking/integration

| File | Nhiệm vụ |
|---|---|
| `AccessControlIT.java` | Kiểm tra tài khoản không đọc/thanh toán/lấy vé của người khác. |
| `BookingConcurrencyIT.java` | Kiểm tra hai yêu cầu cạnh tranh cùng sân/giờ. |
| `DatabaseFixture.java` | Abstract fixture kiểm thử: tạo schema PostgreSQL riêng, tài khoản và dữ liệu thử, dọn schema sau test. |
| `TopUpApprovalIT.java` | Kiểm tra duyệt nạp, lặp thao tác và cạnh tranh không cộng tiền hai lần. |
| `TransactionSchemaIT.java` | Kiểm tra đọc/ghi chọn đúng schema dù phiên DB mất search_path, phục vụ Neon pool. |
| `WalletTransactionIT.java` | Kiểm tra tính nhất quán giao dịch ví/thanh toán. |

### src/test/java/com/ducky/booking/service

| File | Nhiệm vụ |
|---|---|
| `AuthServiceTest.java` | Kiểm thử nghiệp vụ xác thực/OTP. |
| `BookingServiceTest.java` | Kiểm thử giữ sân, thời hạn và thanh toán. |
| `TicketServiceTest.java` | Kiểm thử vé và kiểm tra vé nhiều lần. |
| `TopUpServiceTest.java` | Kiểm thử nghiệp vụ nạp tiền. |
| `WithdrawalServiceTest.java` | Kiểm thử khóa tiền và xử lý rút tiền. |

### src/test/resources

| File | Nhiệm vụ |
|---|---|
| `fixtures.sql` | Dữ liệu ví dùng trong test, không phải dữ liệu Neon thật. |

## Các file riêng trên máy

- `.env`: kết nối Neon, bootstrap Admin và cấu hình riêng; không commit/chia sẻ.
- `.runtime/NEON_ACCOUNTS.txt`: hướng dẫn đăng nhập riêng trên máy.
- `.runtime/`: log, cấu hình chạy thử và bản sao lưu riêng; không phải mã nguồn deploy.
- `.tools/`: Maven, Tomcat và công cụ tải về.
- `target/badminton-booking.war`: bản build để Tomcat chạy; sửa source rồi build lại, không sửa trực tiếp target.

## Thứ tự học/đọc đề xuất

1. Role.java, User.java, Booking.java, Wallet.java.
2. schedule.jsp → schedule.js → api.js.
3. BookingServlet → BookingService → BookingDao/BookingSlotDao.
4. database/01_schema.sql và quan hệ booking/slot/wallet/ticket.
5. BaseServlet, các Filter, session, CSRF.
6. AuthService/EmailSender và TicketServlet/QrCodeGenerator.
7. Kiểm thử và scripts/start.ps1.

## Cập nhật reset mật khẩu và dọn source — 06/12/2026

- PasswordResetServlet nhận yêu cầu email/OTP/mật khẩu mới và giữ quyền reset trong session.
- PasswordResetService kiểm tra USER đã xác minh, giới hạn gửi và xác minh, transaction đổi mật khẩu và thu hồi phiên.
- PasswordResetDao quản lý OTP, quyền reset và các bucket giới hạn trong PostgreSQL.
- TokenDigest băm token entropy cao; PasswordHasher tiếp tục băm mật khẩu và OTP.
- FallbackEmailSender chuyển sang SMTP nếu được bật và Brevo thất bại.
- forgot-password.jsp và password-reset.js cung cấp giao diện ba bước.
- TicketServlet dùng QrCodeGenerator/ZxingQrCodeGenerator; không còn hai bản code tạo PNG trùng nhau.
- AppLifecycleListener gọi AppContext.cleanup(); các lớp job wrapper không sử dụng đã được bỏ.
