# V3 — Registration and UI integrity

- New `registerCustomer` method in `ISalesService`, `SalesController`, `ISalesDAO`, and `DatabaseManager`. No new top-level production class.
- Registration validates required fields, username length/format, email format, password length, and existing session. The UI confirms passwords and clears password arrays after use. Successful registration returns to Login without creating a session.
- Passwords hashed with PBKDF2-HMAC-SHA256 (600,000 iterations, random 16-byte salt). Unique usernames enforced atomically by PostgreSQL `ON CONFLICT`.
- Database default role CUSTOMER; restricted `sales_app` column INSERT grant does not permit writing role/department. Existing V2 installations can apply non-destructive `04_upgrade_registration.sql`.
- All three JTable models remain read-only; GUI modifications use authorized business methods. New users are Customer objects, not a new subclass or role.
- Test coverage: 66 Model/Controller assertions passed; password hash and Swing registration/read-only smoke tests passed. Real PostgreSQL integration test added but not executed in this environment.
- Demo accounts unchanged. No email verification or production backend; still intended as a classroom desktop application.

---

# Review and defense guide

## Mapping lỗi cũ → bản sửa

| Lỗi trong PDF | File/phương pháp sửa |
|---|---|
| Plaintext password, getter/setter password | `DatabaseManager.authenticateUser`: PBKDF2-HMAC-SHA256 600,000 iterations, random salt cho demo; `Person` không lưu password. |
| Hardcoded DB credentials, DB superuser | Env DB_URL/USER/PASSWORD; role `sales_app` với grants hạn chế; không có password DB thật trong source. |
| Authorization chỉ ở GUI | `SalesController.requireAdmin/requireCustomer/requireLogin`: enforce từng nghiệp vụ. GUI chỉ hỗ trợ ẩn/hiện. |
| Lịch sử lộ dữ liệu người khác | `historyOwner()` lấy ID từ session; DAO SQL filter ownership với history/details/cancel. Không lấy ID khách từ form checkout. |
| Login retry, logout chỉ đổi screen | Cooldown local sau 5 lỗi; logout hủy session/cart và xóa UI state. Không trim mật khẩu. |
| Cart vượt stock, quantity âm | `addToCart` cộng số lượng cũ, `changeCartQuantity` đọc stock mới, `OrderItem` kiểm tra quantity. |
| Race condition, stale prices | `createOrder` dùng `SELECT FOR UPDATE` theo thứ tự productId, xác thực giá/stock/active, conditional UPDATE, kiểm tra affected rows, commit/rollback. |
| Discount tự nhập và tổng tiền âm | `Order.automaticDiscount`, `calculateTotal(int)` validate range; DAO tính lại bằng giá đã khóa; DB CHECK policy/tổng tiền. |
| Trạng thái luôn COMPLETED | Enum `Order.Status`: PENDING → COMPLETED hoặc CANCELLED; không phục hồi stock hai lần. |
| Thiếu constraints, cascade xóa lịch sử | CHECK, NOT NULL, unique order/product; FK RESTRICT và archive sản phẩm. |
| double cho tiền | BigDecimal và NUMERIC; rounding HALF_UP tại tổng sau discount. |
| Exception DB bị nuốt | SQL exception được Controller chuyển thành lỗi riêng, không nhầm với login sai; rollback cả SQL/runtime failure. |
| Public attributes/unsafe setters/mutable list | private final fields; no unsafe setters; List.copyOf; immutable OrderItem snapshot; Product.updateStock có kiểm tra. |
| Tight coupling, DAO thiếu interface | ISalesDAO + constructor injection trong Controller; MainFrame nhận ISalesService. |
| Business rules nằm tại View | Controller quản lý session/cart, Order tính toán; MainFrame chỉ đọc input và hiển thị. |
| List<String[]> và string status | Order.Summary, Order.Line record, Order.Status enum. |
| Product edit/delete/restock | Admin edit, stock delta, archive/restore (soft delete để giữ lịch sử). |
| Cart remove/edit, cancel order, detail | Các method tương ứng tại service, DAO và Swing. |
| Invoice, sales analytics | Export PDF đơn giản nhiều trang; dashboard thống kê đơn COMPLETED/PENDING/CANCELLED. |
| Unit/integration test | 51 assertions mock DAO; integration test riêng cho PostgreSQL thật (chưa chạy trong môi trường tạo bản sửa). |

## OOP lecturer questions

- **Why is Person abstract?** Common identity and contact behavior are shared, but roles must provide their own description. `Admin` and `Customer` extend it; login returns `Person` and the UI calls `getRoleDescription()` dynamically.
- **Where is overriding?** Admin/Customer.getRoleDescription, Product.toString, SalesController implements ISalesService, DatabaseManager implements ISalesDAO.
- **Where is overloading?** `Order.calculateTotal()` / `calculateTotal(int)` and `Product.updateStock()` / `updateStock(int)`. `Product.updateStock` changes in-memory state only; SQL persists real stock. `Order.calculateTotal(int)` is used by checkout. 
- **Where are four access levels?** public service methods, private fields/handlers, protected Person constructor and email, package-private OrderItem.productId().
- **Why immutable objects?** Prevent a UI caller from changing identity or historical price, and protect order state with List.copyOf and defensive Product snapshots.
- **Why two interfaces?** View depends on business API; controller depends on DAO API. Constructor injection allows FakeDao in tests without a live DB.
- **How is overselling prevented?** Controller checks cumulative cart quantities. Checkout locks DB product rows, revalidates stock and price, conditionally deducts stock; any failure rolls the entire transaction back.
- **Why not remove the product row?** Archive preserves referential integrity and historical sales details.
- **Why is the discount not typed by users?** The service/domain owns promotion policy; checkout recomputes it against authoritative data.
- **Does the system have production-grade security?** No. It is a classroom desktop client; a trusted backend and server-side authorization/rate limiting are needed before real remote deployment.

## Suggested demo order

1. Admin logs in and creates product stock = 1, price = $100.
2. Admin logout; Customer 1 logs in. Add one item; second add should be rejected. Check auto discount 5% and final $95.
3. Place order → PENDING, stock decreases. Customer 2 logs in and cannot see Customer 1's order.
4. Customer 1 cancels the pending order → stock returns to 1. Another cancel fails. Admin can see cancelled order.
5. Place another order and Admin marks COMPLETED; sales summary updates. Export PDF.
6. Show `SalesController.java`, `ISalesService.java`, `Order.java`, `Person.java`, then `DatabaseManager.createOrder` to answer lecturer.
