# Online Sales Management System — V3 (Public Customer Registration)

Java 21 • Swing • PostgreSQL • JDBC • Maven. This is a standalone replacement reconstructed from the supplied 49-page project PDF, not a patch against a verified GitHub checkout. The original project and database are not modified by this ZIP. V3 adds self-service Customer registration to the V2 implementation.

## Nâng cấp từ V2 (nếu đã cài database online_sales_fixed)

1. Sao lưu database hiện tại. Không chạy lại 01_schema.sql hoặc 02_demo_data.sql nếu đã tạo bảng/tài khoản.
2. Trong pgAdmin, kết nối **online_sales_fixed** bằng DB owner, chạy `database/04_upgrade_registration.sql`. Script chỉ thêm default CUSTOMER và quyền INSERT giới hạn cho role `sales_app`, giữ nguyên tài khoản và dữ liệu cũ. Nếu role ứng dụng có tên khác, điều chỉnh tên role trong script trước khi chạy. Role này phải tồn tại, không phải superuser hoặc chủ sở hữu bảng, không kế thừa quyền ghi role của user.
3. Mở thư mục V3 trong IntelliJ, giữ nguyên DB_URL, DB_USER, DB_PASSWORD từ V2. Chạy `view.MainFrame`.
4. Nếu chưa có database V2, dùng hướng dẫn cài mới bên dưới (chạy 01, 02, 03; không cần 04).

## 1. Chạy trên Windows / IntelliJ IDEA (cài mới)

1. Giải nén ZIP vào thư mục mới. Giữ nguyên project cũ để đối chiếu.
2. Mở pgAdmin 4 → Databases → Create → Database, đặt tên **online_sales_fixed**. Không chạy schema mới đè lên database cũ.
3. Chọn database mới → Query Tool → mở `database/01_schema.sql` và Execute. Chạy tiếp `database/02_demo_data.sql` nếu cần tài khoản và sản phẩm demo. Mỗi file chỉ chạy một lần trên DB mới.
4. Khuyến nghị tạo login role `sales_app` bằng pgAdmin (Login/Group Roles → Create; bật Can login, đặt mật khẩu riêng mạnh, không cấp superuser). Sau đó chạy `database/03_app_permissions.sql` trong database mới bằng tài khoản owner.
5. IntelliJ → File → Open → chọn thư mục project có `pom.xml`. Import Maven, chọn Project SDK Java 21. Maven tải PostgreSQL JDBC driver tự động. Không cần tải JAR thủ công.
6. Run → Edit Configurations → tạo Application, Main class: `view.MainFrame`, module của project, JDK 21. Trong Environment variables thêm:
   - `DB_URL=jdbc:postgresql://localhost:5432/online_sales_fixed`
   - `DB_USER=sales_app`
   - `DB_PASSWORD=<mật khẩu database của role sales_app>`
7. Run `MainFrame.java`. Database server phải đang chạy. Nếu dùng PowerShell có Maven trong PATH, có thể chạy:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/online_sales_fixed'
$env:DB_USER = 'sales_app'
$env:DB_PASSWORD = Read-Host 'Database password' -MaskInput  # PowerShell 7.2+
mvn compile exec:java
```

PowerShell cũ: nhập biến qua IntelliJ Run Configuration thay vì lưu mật khẩu vào script. Không commit thông tin kết nối lên GitHub. `DB_PASSWORD` là mật khẩu PostgreSQL, KHÁC mật khẩu login app.

### Tài khoản demo (chỉ cho DB thử nghiệm)

| Username | Password | Role |
|---|---|---|
| admin | DemoOnly!2026 | Admin |
| customer1 | DemoOnly!2026 | Customer |
| customer2 | DemoOnly!2026 | Customer |

Đây là mật khẩu công khai dùng để demo. Không dùng cho DB thật hoặc DB cloud công khai. Không sử dụng lại thông tin cá nhân/mật khẩu từ PDF. Để tạo hash riêng chạy `java tools/HashPassword.java` trong terminal, nhập mật khẩu, sau đó dùng hash sinh ra để INSERT user hoặc UPDATE password_hash bằng tài khoản quản trị database. Không nhập mật khẩu thật vào file SQL.

## 2. Chức năng

- Self-service registration: chọn **Create new account** trên Login. Nhập username (3–100 ký tự ASCII được cho phép, phân biệt chữ hoa/thường), full name, email, shipping address, password (12–1024 ký tự) và confirm password. Email được kiểm tra định dạng cơ bản, chưa xác minh quyền sở hữu và không dùng làm khóa unique. Username duy nhất theo database. Password được băm PBKDF2-HMAC-SHA256 với salt ngẫu nhiên riêng cho mỗi tài khoản. Không có trường chọn role; DB tự gán CUSTOMER. Đăng ký xong quay lại Login, không tự đăng nhập.
- Ba tài khoản demo vẫn giữ nguyên; có thể tạo thêm Customer không giới hạn cố định số lượng trong code.
- Các bảng Product, Cart, History và Order Details chỉ đọc. Admin chỉnh sản phẩm bằng các nút chuyên biệt, Customer chỉnh giỏ hàng qua nút Change quantity / Remove selected.
- Login, logout; giới hạn 5 lần sai liên tiếp / chờ 30 giây trong một tiến trình app.
- Admin: thêm/sửa sản phẩm, chỉnh tồn kho, archive/restore thay vì xóa cứng, xem tất cả đơn hàng, xác nhận hoàn tất hoặc hủy đơn PENDING, xem doanh thu của đơn COMPLETED.
- Customer: xem/tìm sản phẩm active, thêm/sửa/xóa dòng cart, checkout, xem chi tiết và lịch sử riêng, hủy đơn PENDING của mình.
- Automatic discount do hệ thống tính: dưới $100 = 0%, từ $100 đến dưới $200 = 5%, từ $200 = 10%. Đây là quy tắc mẫu được chọn cho bản sửa, không phải chính sách gốc của giảng viên.
- Checkout lưu đơn PENDING và trừ stock; hủy PENDING hoàn lại stock trong transaction. Admin đánh dấu COMPLETED khi xử lý xong. Không có payment gateway, nên COMPLETED không có nghĩa đã thanh toán online.
- Xuất invoice PDF nhiều trang từ lịch sử đơn. PDF đơn giản dùng font Helvetica, ký tự ngoài ASCII được chuyển dấu hoặc thay thế. Không phải hóa đơn điện tử pháp lý.
- Lịch sử có filter theo ID/tên/status và số liệu tổng hợp doanh thu đơn hoàn tất.

## 3. Kiến trúc

```
MainFrame -> ISalesService -> SalesController -> ISalesDAO -> DatabaseManager -> PostgreSQL
                               |                            |
                               +--- shared model classes ---+
```

`MainFrame.main()` là composition root (tạo dependencies); event handlers chỉ gọi service. 9 top-level production classes + 2 interfaces, có nested enum/records/helper interface. Nếu lecturer đếm cả nested types hoặc interfaces trong giới hạn 5–10, cần xác nhận lại quy tắc đếm. Giữ 4 package và không dùng ORM/Spring.

Xem `docs/CHANGELOG.md` để biết thay đổi theo class và chuẩn bị vấn đáp.

## 4. Kiểm thử

### Không cần PostgreSQL

Windows: chạy `test.bat` trong terminal tại project. Linux/macOS: `bash test.sh`. Cần JDK 21.

66 assertions kiểm tra Model + Controller với Fake DAO: role, cart, discount, session, encapsulation, lỗi DB, rate limiting, v.v. `mvn test` không thay thế script này vì các test là chương trình Java độc lập, không dùng JUnit.

### PostgreSQL thật (CHỈ DÙNG DATABASE DEMO BỎ ĐƯỢC)

Sau khi setup schema, seed và env như trên, chạy:

```powershell
$env:ALLOW_DISPOSABLE_DB_TEST = 'YES'
mvn test-compile exec:java "-Dexec.mainClass=PostgresIntegrationTest" "-Dexec.classpathScope=test"
Remove-Item Env:ALLOW_DISPOSABLE_DB_TEST
```

Test tạo sản phẩm riêng và đơn thử thật, để lại các bản ghi audit. Test cũng đăng ký tài khoản mới, kiểm tra username trùng, đăng nhập, đặt hàng và quyền xem lịch sử. Nó chạy hai checkout đồng thời cho một sản phẩm cuối cùng; xác nhận chỉ một người mua thành công, kiểm tra ownership và hủy đơn hoàn tồn kho đúng một lần. Không chạy trên dữ liệu thật.

### Trạng thái xác minh tại môi trường tạo bản sửa

- `javac --release 21`: PASS cho toàn bộ source chính và hai test classes.
- `SalesControllerTest`: 66 PASS (bao gồm 15 kiểm tra mới cho đăng ký).
- Kiểm tra Java PBKDF2: 3 hash demo xác thực đúng và từ chối mật khẩu sai; hash đăng ký mới có salt khác nhau và xác thực đúng.
- Swing smoke test: MainFrame mở được, chuyển sang màn hình đăng ký và xác nhận cả ba JTable không chỉnh sửa trực tiếp được.
- PDF smoke test: tạo PDF 3 trang, pdfinfo đọc được A4.
- **Chưa chạy PostgreSQL integration test / Maven build trực tuyến / end-to-end login checkout trên PostgreSQL thật**, vì môi trường không có PostgreSQL server, Maven hoặc driver jar. Không khẳng định đã kiểm thử hoàn chỉnh DB. Chạy integration test trên máy của nhóm trước khi nộp.

## 5. Các giới hạn còn lại

- Đây là desktop application kết nối trực tiếp PostgreSQL qua shared DB role. Quyền trong Controller không phải biên giới bảo mật chống lại người có thể sửa client hoặc lấy thông tin kết nối DB. Để triển khai thực tế cần backend đáng tin cậy, không phát DB credentials cho khách, TLS có kiểm tra chứng chỉ, rate limiting phía server và phân quyền DB thích hợp. Không đưa DB ra internet chỉ để demo.
- Chưa có email verification, password reset, CAPTCHA hoặc chống spam đăng ký phía server; không công khai database để nhận khách thật qua Internet.
- Rate limit chỉ tồn tại trong tiến trình hiện tại; restart hoặc nhiều client có thể vượt nó. Không thay thế rate limiting server-side.
- Không chuyển/migrate dữ liệu database cũ tự động. Bản mới có schema thay đổi (password_hash, subtotal, discount_percent, active...). Sao lưu DB cũ, chuẩn hóa dữ liệu và chuyển riêng nếu cần giữ lịch sử thật. Không chạy script schema vào DB cũ.
- DatabaseManager vẫn gom các DAO nghiệp vụ, MainFrame vẫn gom 4 màn hình để giữ số class nhỏ; có thể tách sau nếu đề cho phép. Không có pagination, audit log đầy đủ, payment hay vận chuyển thật. Commit bị mất kết nối có thể dẫn đến trạng thái chưa rõ; production cần idempotency key để chống đặt trùng khi retry.
- PDF chỉ là bản receipt/demo; chưa hỗ trợ đầy đủ Unicode. Report cũ cần cập nhật class diagram, access modifiers, SQL schema, discount rule và screenshots theo code mới.
