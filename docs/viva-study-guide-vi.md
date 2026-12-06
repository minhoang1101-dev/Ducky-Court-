# Ducky Court — tài liệu học và vấn đáp

Cập nhật 06/12/2026 theo mã nguồn trong `D:\Finalbadmintoncourt-main\Finalbadmintoncourt-main`. Xem thêm `project-explained-vi.md` để tra nhiệm vụ từng file. Tài liệu này mô tả bản đang triển khai, không coi các yêu cầu cũ đã thay đổi là chức năng hiện tại.

## 1. Bài giới thiệu khoảng một phút

“Ducky Court là website đặt sân cầu lông. Người dùng đăng ký bằng email và mật khẩu, xem giờ trống, giữ sân trong 5 phút và thanh toán bằng ví để nhận vé QR. Admin xem lịch, kiểm tra vé và xử lý yêu cầu nạp/rút tiền. Project dùng Java 21, Jakarta Servlet/JSP, JavaScript và PostgreSQL lưu trên Neon; không dùng Spring Boot hay ORM. Em chia xử lý thành Presentation, Business và Data Access. Servlet nhận HTTP, Service kiểm tra nghiệp vụ, DAO dùng JDBC truy cập database. Các thao tác thay đổi tiền và booking chạy trong transaction để dữ liệu nhất quán.”

Đăng ký chấp nhận mọi email hợp lệ; xác minh OTP phụ thuộc EMAIL_VERIFICATION_REQUIRED. Đây không phải Google Sign-In. Quên mật khẩu luôn yêu cầu OTP, chỉ dành cho USER đã xác minh; ADMIN không dùng luồng này.

## 2. Chỉ vào ảnh 3-tier và giải thích

```mermaid
flowchart RL
  G[GUI: JSP, CSS, JavaScript] <-->|HTTP và JSON| C[Servlet tiếp nhận request]
  C <--> S[Service xử lý nghiệp vụ]
  S <--> D[DAO và JDBC]
  D <--> N[(PostgreSQL trên Neon)]
```

| Vị trí trong ảnh của đề | Đối chiếu project | Giải thích khi chỉ vào hình |
|---|---|---|
| GUI bên phải | WEB-INF/views, assets/css, assets/js | Nhận thao tác và hiển thị kết quả, không trực tiếp truy vấn DB. |
| Controller/classes ở giữa | Servlet và Service | Servlet chuyển yêu cầu HTTP thành lời gọi Java; Service quyết định nghiệp vụ. |
| Database management bên trái | DAO, JdbcTransactionManager, DatabaseConnection | Chạy SQL có tham số, quản lý transaction và kết nối. |
| Hình trụ Database | PostgreSQL trên Neon | Lưu tài khoản, sân, booking, ví và vé. |

Phân loại logic chính thức trong repository: **Presentation = JSP/JS và Servlet; Business = Service; Data Access = DAO/JDBC**. Trong ảnh đề, khối xử lý ở giữa gộp Servlet với Service để diễn tả luồng. Nêu rõ quy ước này, không lúc thì gọi DAO là Business, lúc thì gọi Service là Data Access.

Frontend/backend là phân biệt nơi thực thi: frontend chạy trong trình duyệt; Servlet, Service và DAO đều là backend. Database là nơi lưu trữ. Model/DTO là đối tượng dùng giữa các lớp, không phải tầng thứ tư. Đây là ứng dụng WAR phân tầng, không phải ba microservice độc lập.

## 3. Người sử dụng và quyền

| Vai trò | Chức năng |
|---|---|
| Khách chưa đăng nhập | Xem trang chủ, lịch công khai; đăng ký, đăng nhập. Đây không phải giá trị role trong DB. |
| USER | Giữ sân, thanh toán, xem booking/vé/ví của mình, tạo yêu cầu nạp/rút. |
| ADMIN | Xem người đặt trên lịch, kiểm tra QR, duyệt nạp, xử lý rút và điều chỉnh ví có lý do. |

Role.java chỉ có USER và ADMIN. Không có Host trong bản này. Admin không phải class kế thừa User; cả hai dùng record User và phân biệt bằng role. AdminFilter chặn route quản trị; các Service kiểm tra quyền trước thao tác tài chính. Người dùng không được tự gửi role=ADMIN để nâng quyền.

## 4. Năm luồng cần thuộc

### A. Đăng ký hiện tại — không OTP

`register.jsp → auth.js → api.js → RegisterServlet → AuthService → RegistrationValidator/UserDao/PasswordHasher → users + wallets`

1. Form gửi họ tên, email, điện thoại, mật khẩu.
2. Server kiểm tra định dạng và dữ liệu trùng; không chỉ tin JavaScript.
3. Mật khẩu được băm PBKDF2-HMAC-SHA256 với salt ngẫu nhiên.
4. User được tạo với role USER, tài khoản được kích hoạt, ví khởi đầu 0đ.
5. RegisterServlet tạo session đăng nhập, đổi session ID, cấp lại CSRF token.
6. Frontend chuyển về trang tiếp theo; không mở OTP và không gọi SMTP.

`EMAIL_VERIFICATION_REQUIRED=false` là chế độ hiện tại. Khi bật true và cấu hình SMTP, register tạo yêu cầu OTP; xác minh xong mới đăng nhập. `verified` trong schema hiện được dùng như cờ kích hoạt cho phép truy cập; ở chế độ không OTP nó **không chứng minh người dùng sở hữu hộp thư**. Không nói với giáo viên rằng bỏ OTP mà vẫn xác minh email.

### B. Giữ sân

`schedule.jsp/schedule.js → POST /api/bookings/hold → BookingServlet → BookingService → CourtDao/BookingDao/BookingSlotDao`

Kiểm tra ngày trong hôm nay đến 7 ngày tới, giờ 06:00–21:00, thời lượng liên tục cùng sân. Khóa bản ghi sân trong transaction, kiểm tra lại giờ sau khi chờ khóa, kiểm tra slot trống, ghi booking PENDING và từng slot. Hạn giữ 5 phút được lưu theo server; tải lại trang không gia hạn.

### C. Thanh toán và vé

`booking.js → POST /api/bookings/pay → BookingServlet → BookingService → WalletDao/WalletTransactionDao/BookingDao/TicketDao`

Khóa booking và ví; kiểm tra đúng chủ, booking còn hạn và số dư khả dụng. Trong cùng transaction: trừ ví, ghi sổ giao dịch, chuyển booking PAID, tạo vé. Commit khi tất cả thành công; lỗi thì rollback. Thanh toán lại booking PAID trả kết quả cũ, không trừ thêm tiền.

### D. Nạp và rút

- Nạp: tạo yêu cầu và mã đối chiếu → User chuyển khoản và báo đã chuyển → Admin kiểm tra tiền thực nhận rồi approve → tăng ví và ghi sổ. Bấm “đã chuyển” không tự cộng tiền.
- Rút: User gửi yêu cầu → tăng reserved để khóa tiền → Admin xác nhận đã chuyển thì giảm balance và reserved; từ chối chỉ giảm reserved để giải khóa.
- `available = balance - reserved`. Các ví dụ tiền trong dataset là giả lập, không phải tiền ngân hàng thật.
- requestKey giúp retry không tạo giao dịch trùng. Gửi lại cùng key nhưng đổi số tiền hoặc thông tin người nhận bị từ chối.

### E. Admin kiểm tra QR

`admin/check-in.jsp + check-in.js → AdminCheckInServlet → TicketService → TicketDao + BookingDao`

Ảnh QR được đọc bằng jsQR; nội dung token gửi server. Server tìm vé và xác nhận booking PAID, rồi trả thông tin. QR chứa token ngẫu nhiên, không phải mật khẩu. Vé có thể kiểm tra nhiều lần; scan_count ghi số lần kiểm tra. Đây không phải vé chỉ sử dụng một lần.

## 5. Những file nên mở khi vấn đáp

| Chủ đề hỏi | File nên mở |
|---|---|
| Endpoint và HTTP | controller/BookingServlet.java, controller/BaseServlet.java |
| Nghiệp vụ và transaction | service/BookingService.java |
| SQL và chống trùng | dao/BookingSlotDao.java, database/01_schema.sql |
| Session, quyền, CSRF | filter/, security/CsrfTokenManager.java |
| Đăng ký/mật khẩu | service/AuthService.java, security/PasswordHasher.java |
| Interface và triển khai | integration/email/EmailSender.java, SmtpEmailSender.java |
| QR và interface | integration/qr/QrCodeGenerator.java, ZxingQrCodeGenerator.java |
| Ví/tiền | service/WalletService.java, WithdrawalService.java |
| Neon | config/DatabaseConnection.java, dao/JdbcTransactionManager.java |
| Giao diện | WEB-INF/views/schedule.jsp, assets/js/schedule.js, assets/js/api.js |
| Khởi động | listener/AppLifecycleListener.java, WEB-INF/web.xml |

Đường dẫn Java tính từ src/main/java/com/ducky/booking; đường dẫn giao diện tính từ src/main/webapp. Không sửa target để đổi source.

## 6. Java OOP trong project

- **Đóng gói:** Service có các dependency private final; code ngoài gọi phương thức nghiệp vụ thay vì sửa trực tiếp biến nội bộ. Record cung cấp dữ liệu bất biến ở cấp field, không tự đảm bảo bất biến sâu cho mọi cấu trúc lồng nhau.
- **Kế thừa:** BaseServlet extends HttpServlet; BookingServlet và các Servlet khác extends BaseServlet. Các Service extends ServiceSupport để dùng kiểm tra chung.
- **Trừu tượng:** BaseServlet, ServiceSupport là abstract class. EmailSender và QrCodeGenerator là interface.
- **Đa hình:** AuthService nhận EmailSender; khi chạy có thể truyền SmtpEmailSender, khi test truyền lambda gửi giả. Cùng hợp đồng, triển khai khác nhau.
- **Override:** Servlet con override doGet/doPost. Implementation QR/email thực hiện phương thức của interface.
- **Overload:** TopUpService có create(uid, amount) và create(uid, amount, key).
- **Enum:** Role, BookingStatus, WithdrawalStatus… giới hạn tập trạng thái hợp lệ; không dùng chuỗi tùy ý ở mọi nơi.
- **Record:** User, Booking và một số Model/DTO biểu diễn dữ liệu; compiler tạo constructor/accessor/equals/hashCode/toString. Không có Hibernate/JPA.

```mermaid
classDiagram
  HttpServlet <|-- BaseServlet
  BaseServlet <|-- BookingServlet
  BaseServlet <|-- RegisterServlet
  ServiceSupport <|-- BookingService
  ServiceSupport <|-- AuthService
  EmailSender <|.. SmtpEmailSender
  QrCodeGenerator <|.. ZxingQrCodeGenerator
  AuthService --> EmailSender : sử dụng
```

Mũi tên tam giác liền là kế thừa class; nét đứt là implements interface. Quan hệ sử dụng Service/DAO không phải kế thừa.

## 7. 30 câu hỏi vấn đáp và cách trả lời

| Câu hỏi | Trả lời trọng tâm |
|---|---|
| 1. Vì sao chia 3 tầng? | Tách hiển thị, nghiệp vụ và SQL để thay đổi/kiểm thử từng phần dễ hơn. |
| 2. MVC có giống 3-tier không? | Không hoàn toàn. MVC phân vai Model/View/Controller; 3-tier phân trách nhiệm Presentation/Business/Data Access. Có thể dùng cả hai. |
| 3. Servlet có phải frontend? | Không, nó chạy trên Tomcat ở server, nhận HTTP và gọi Service. |
| 4. Vì sao cần Service nếu đã có Controller? | Nghiệp vụ như đủ tiền/hết hạn/transaction cần tập trung, không rải vào các HTTP handler. |
| 5. DAO là gì? | Data Access Object; chứa SQL đọc/ghi database, không phụ trách giao diện. |
| 6. Interface có phải giao diện web? | Không. Java interface là hợp đồng phương thức; giao diện web là JSP/CSS/JS. |
| 7. Abstract class khác interface? | Abstract class có thể giữ state/implementation dùng chung; interface định nghĩa hợp đồng, có thể có default method nhưng interface dự án hiện rất nhỏ. |
| 8. Abstract class bắt buộc có abstract method? | Không. BaseServlet/ServiceSupport dùng để chia sẻ xử lý, không cần khai báo abstract method. |
| 9. Admin kế thừa User không? | Không. User chứa enum role; phân quyền bằng dữ liệu và kiểm tra server. |
| 10. Model và DTO khác gì? | Model biểu diễn khái niệm nghiệp vụ; DTO chọn dữ liệu trao đổi, ví dụ lịch công khai không trả người đặt. |
| 11. GET và POST khác gì trong bài? | GET đọc trang/dữ liệu; POST đăng ký, giữ sân, thanh toán, nạp/rút và thao tác thay đổi. |
| 12. JSP khác JavaScript? | JSP được Tomcat xử lý thành HTML; JavaScript chạy trong trình duyệt để xử lý tương tác và gọi API. |
| 13. JSON là gì? | Định dạng dữ liệu trao đổi; API dùng success/data/code/message/serverNow. |
| 14. Session lưu ở đâu? | Session do Tomcat quản lý phía server; trình duyệt giữ cookie ID để liên kết phiên. |
| 15. Vì sao lấy userId từ session? | Tránh người dùng sửa request để thao tác booking/ví của người khác. |
| 16. CSRF là gì? | Chống trang khác lợi dụng cookie phiên để gửi lệnh thay đổi dữ liệu; POST cần token khớp session. |
| 17. Mật khẩu lưu thế nào? | Hash PBKDF2 có salt và số vòng; không lưu plaintext, không mã hóa để giải ngược. |
| 18. SQL injection được hạn chế thế nào? | PreparedStatement gán tham số tách khỏi SQL; không nối dữ liệu người dùng thành câu lệnh. |
| 19. Hai người chọn cùng sân cùng giờ? | Khóa khi xử lý và khóa chính court_id/play_date/start_hour trong DB chặn hai lượt chiếm cùng slot. |
| 20. Transaction là gì? | Nhóm thao tác cùng commit hoặc rollback; thanh toán không được trừ ví riêng rồi thất bại khi tạo vé. |
| 21. Vì sao một booking có nhiều slot? | Booking là một lượt đặt; mỗi slot giữ một giờ. duration=2 tạo hai slot liên tiếp. |
| 22. Tính giờ kết thúc thế nào? | start_hour + duration. Không cần cột end_hour trùng dữ liệu. |
| 23. Người dùng sửa giá trên frontend thì sao? | Server lấy giá từ cấu hình và tự tính tổng; không tin giá client gửi. |
| 24. Hết 5 phút mà trang chưa refresh? | Service kiểm tra giờ server; job dọn và kiểm tra theo request hỗ trợ, frontend không quyết định hiệu lực. |
| 25. Bấm thanh toán hai lần? | Khóa bản ghi và kiểm tra trạng thái PAID; không trừ tiền lần hai. Các yêu cầu tạo có requestKey. |
| 26. Tiền rút đang chờ dùng đặt sân được không? | Không; reserved bị trừ khỏi available. |
| 27. Neon có thay thế backend? | Không. Neon cung cấp PostgreSQL; Servlet/Service vẫn chạy trên Tomcat. Console chỉ là công cụ quản lý. |
| 28. Vì sao dùng SET LOCAL search_path? | Kết nối pool có thể đổi phiên DB giữa transaction; mỗi transaction phải chọn đúng schema. |
| 29. Bỏ OTP có xác minh được chủ email không? | Không. Bản demo hiện chỉ kiểm tra định dạng/trùng email; bật OTP và SMTP sau mới xác minh hộp thư. |
| 30. Đã kiểm thử gì, còn giới hạn gì? | Có kiểm thử OTP khi bật, đăng ký không OTP, quyền sở hữu, cạnh tranh đặt sân, ví/retry, schema pool; ngân hàng thật/camera thật/triển khai HTTPS còn cần kiểm tra. |

## 8. Quan hệ 10 bảng cần nhớ

| Bảng | Ý nghĩa/quan hệ |
|---|---|
| users | Tài khoản và role; một người có nhiều bookings. |
| wallets | Một ví cho một User, account_id tham chiếu users. |
| wallet_transactions | Sổ thay đổi tiền của User; không chỉ lưu số dư cuối. |
| courts | Danh mục sân. |
| bookings | Người đặt, sân, ngày, start_hour, duration, giá, tổng tiền và trạng thái. |
| booking_slots | Từng giờ thuộc booking; khóa chính sân/ngày/giờ. |
| tickets | Một vé cho một booking đã trả tiền; token duy nhất. |
| topup_requests | Yêu cầu nạp, người duyệt và trạng thái. |
| withdrawal_requests | Yêu cầu rút, thông tin nhận, người xử lý và lý do. |
| email_verifications | OTP khi bật xác minh; đăng ký không OTP không ghi bảng này. |

Tiền dùng số nguyên long/bigint đơn vị VND để tránh sai số float. PostgreSQL còn có CHECK giữ balance/reserved hợp lệ và unique chống dữ liệu trùng.

## 9. Kịch bản demo khoảng 5 phút

1. Mở trang chủ và lịch; chỉ ra giờ trống/đã đặt.
2. Đăng ký bằng địa chỉ demo hợp lệ, thông tin chưa trùng; vào thẳng ứng dụng, ví 0đ. Không dùng thông tin cá nhân của người khác.
3. Đăng nhập User mẫu có số dư giả lập để chọn một giờ tương lai còn trống; giữ và thanh toán, mở vé.
4. Mở lịch sử/ví để thấy booking và bút toán tương ứng.
5. Đăng nhập Admin, xem người đặt trên lịch, nhập/quét vé để kiểm tra.
6. Mở Neon schema ducky_booking để chỉ users/bookings/booking_slots/tickets; không mở mật khẩu/hash trước lớp.
7. Nếu cần nạp/rút thật, giải thích QR ngân hàng chưa cấu hình và Admin xác nhận thủ công. Không trình bày dữ liệu giả lập như giao dịch thật.

## 10. Những câu không nên khẳng định

- Không nói đã dùng Spring Boot/JPA hoặc Google OAuth: project không dùng.
- Không nói backend là mỗi Controller, hoặc DAO chính là database.
- Không nói đã xác minh email khi OTP đang tắt.
- Không nói QR tự xác nhận chuyển khoản ngân hàng.
- Không nói website online 24/7: localhost cần Tomcat đang chạy trên máy.
- Không nói mọi chức năng đã thử với dịch vụ thật: phân biệt test PostgreSQL, dữ liệu Neon giả lập và SMTP/ngân hàng/camera thật.

## 11. Muốn bật OTP lại

Điền SMTP thật, đặt `EMAIL_VERIFICATION_REQUIRED=true` trong `.env`, khởi động lại server. Đăng ký mới sẽ quay lại luồng xác minh. Tài khoản đã kích hoạt khi OTP tắt vẫn được giữ trạng thái; đổi cấu hình không tự chứng minh hay xác minh lại email của các tài khoản đó. Nếu cần bắt tất cả xác minh lại phải có luồng migration riêng, không làm tự động.
