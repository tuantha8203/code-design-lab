# P2. Builder

> **Nhóm:** Design pattern · **Thứ tự làm:** 6/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/06-P2-builder.md](../learning/06-P2-builder.md)  
> Trước: [S4. Interface Segregation](05-S4-interface-segregation.md) · Sau: [F3. Hàm thuần: functional core, imperative shell](07-F3-ham-thuan-functional-core-imperative-shell.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** dựng một object nhiều phần từng bước, với giá trị mặc định hợp lý.
- **Chỗ áp dụng:** dữ liệu test cho `Coupon` và `Order`: `aCoupon().expiringOn(yesterday).build()`, `anOrder().by("alice").withCoupon("SALE10").build()`.
- **Nỗi đau:** CR4. Sau S5, phần chuẩn bị của mỗi test đã ngắn (1 tới 3 dòng), nhưng **khó đọc**:
    - `coupon("PERCENT", 10, 0, TODAY.minusDays(1), 0, 100)` có 6 giá trị, trong khi test chỉ muốn nói "hết hạn hôm qua".
    - `new Order(...)` có 10 tham số, 4 `Money` đứng liền nhau, đổi chỗ vẫn biên dịch được.
    - Thêm một field vào `Coupon` hoặc `Order` là phải sửa mọi test gọi constructor.
- **Việc làm:**
  1. `CouponBuilder` và `OrderBuilder` trong `src/test`. Mọi field có giá trị mặc định hợp lý; `build()` vẫn đi qua constructor nên invariant vẫn được kiểm tra.
  2. Sửa `PricingServiceTest`, `OrderTest` để dùng builder, bỏ các hàm phụ cũ.
- **Không làm:** builder cho code chính. 10 tham số của `Order` trong `checkout` và `JdbcOrderRepository` có cách chữa hợp hơn: cho `Order` giữ một `PriceBreakdown` thay cho 4 `Money` rời.
- **Không nên dùng khi:** object chỉ vài field và tên field đã rõ (`Money`, `OrderLine`, `Product`); một lời gọi constructor là đủ.
- **Xong khi:** mỗi test chỉ nêu những giá trị ảnh hưởng tới kết quả của nó; trong `src/test`, `new Coupon(` và `new Order(` chỉ còn nằm trong builder và class giả.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/06-P2-builder.md`](../learning/06-P2-builder.md)
