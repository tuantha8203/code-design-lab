# S5. Dependency Inversion

> **Nhóm:** SOLID · **Thứ tự làm:** 4/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/04-S5-dependency-inversion.md](../learning/04-S5-dependency-inversion.md)  
> Trước: [S1. Single Responsibility](03-S1-single-responsibility.md) · Sau: [S4. Interface Segregation](05-S4-interface-segregation.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** nghiệp vụ không phụ thuộc hạ tầng; cả hai phụ thuộc một abstraction do phía nghiệp vụ định nghĩa. Đi kèm: dependency injection qua constructor, composition root, Repository.
- **Chỗ áp dụng:** `PricingService` và `OrderService.checkout`. Chúng gọi thẳng repository JDBC cụ thể, `EmailService` và `LocalDate.now()`.
- **Nỗi đau:** CR4 (mục 4 và 8 của [NOTES.md](../../NOTES.md)).
    - Không test được luật mã và cách tính tiền mà không dựng PostgreSQL.
    - Test không điều khiển được ngày, nên ca "mã hết hạn hôm nay" có thể đỏ nếu chạy đúng nửa đêm.
    - Không kiểm tra được email có được gửi hay không, vì nó chỉ in ra màn hình.
- **Việc làm:**
  1. Package `repository` chỉ còn interface: `ProductRepository`, `CartRepository`, `CouponRepository`, `OrderRepository`. Giữ nguyên tên để service không phải sửa import. Package này thuộc phía nghiệp vụ, không import `java.sql`.
  2. Package mới `infra` chứa hạ tầng: `Database` và các bản `JdbcProductRepository`, `JdbcCartRepository`, `JdbcCouponRepository`, `JdbcOrderRepository`.
  3. Package `service` định nghĩa interface `Notifier`. `EmailService` thành `ConsoleEmailNotifier` trong `infra`.
  4. `PricingService` và `OrderService` nhận `java.time.Clock` (có sẵn trong Java) thay cho `LocalDate.now()`.
  5. `Main` là nơi duy nhất biết bản cụ thể nào được dùng. Bước 1 tới 5 chỉ đổi cấu trúc: file golden không được đổi.
  6. Làm lại CR4: viết bản in-memory trong `src/test`, rồi viết unit test cho `PricingService` và `checkout`, ngày "hôm nay" cố định. Ba ca dùng mã `BUY2GET1` và `FREESHIP` để lại tới khi làm lại CR1, vì nhánh này chưa có hai loại mã đó.
- **Không tạo interface cho:** `PricingService`, `CartService` và các service khác (chỉ có một bản); `PaymentService` (không chạm hạ tầng, test dùng được với `setMode("ok")`; interface cho nó là việc của CR5 và P3).
- **Bẫy:** tạo interface cho mọi class, kể cả class chỉ có một implementation và không cần thay khi test.
- **Xong khi:** `model`, `service`, `repository`, `controller` không import `java.sql` hay `infra` (kiểm bằng grep); làm xong CR4: unit test cho tính giá và `checkout` chạy được khi tắt Docker.
- **Tài liệu:** mục 3.6.1, 5.2.3, 6, 10.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/04-S5-dependency-inversion.md`](../learning/04-S5-dependency-inversion.md)
