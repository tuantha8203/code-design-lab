# S4. Interface Segregation

> **Nhóm:** SOLID · **Thứ tự làm:** 5/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/05-S4-interface-segregation.md](../learning/05-S4-interface-segregation.md)  
> Trước: [S5. Dependency Inversion](04-S5-dependency-inversion.md) · Sau: [P2. Builder](06-P2-builder.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** người dùng không nên phải phụ thuộc vào method họ không dùng. Interface nên hẹp, nhưng không vụn.
- **Chỗ áp dụng:** interface `OrderRepository`, 10 method, 3 nhóm người dùng không trùng nhau method nào:

  | Người dùng | Method nó gọi |
  | --- | --- |
  | `PricingService` | `countByCoupon`, `countByCustomerAndCoupon` |
  | `OrderService` | `insert`, `insertLine`, `findById`, `updateStatus` |
  | `ReportService` | `sumRevenueOn`, `topProducts`, `discountsByCoupon`, `findAll` |

- **Nỗi đau:** CR4 (mục 3 của [NOTES.md](../../NOTES.md)).
    - `InMemoryOrderRepository` phải có 3 method báo cáo chỉ để ném `UnsupportedOperationException`.
    - Thêm một báo cáo mới là phải sửa class giả dùng để test tính giá và `checkout`.
    - Nhìn constructor của `PricingService` tưởng nó tạo và sửa được đơn, trong khi nó chỉ đếm lượt dùng mã.
- **Việc làm:**
  1. Tách `OrderRepository` theo người dùng: `CouponUsage` (đếm lượt dùng mã), `OrderRepository` (lưu, đọc, đổi trạng thái đơn), `ReportQueries` (số liệu báo cáo). Cả ba nằm trong package `repository`.
  2. `JdbcOrderRepository` cài đặt cả ba, không tách class và không đổi câu SQL nào.
  3. Mỗi service chỉ nhận interface nó cần. `Main` truyền cùng một object `JdbcOrderRepository` vào cả ba chỗ. File golden không được đổi.
  4. Làm lại phần class giả của CR4: bỏ các method chỉ để ném lỗi.
- **Không tách:** `ProductRepository`, `CartRepository`, `CouponRepository`. Chúng có 2 tới 5 method, và chưa class giả nào phải viết method thừa chỉ để ném lỗi.
- **Bẫy:** mỗi method một interface, khiến một service phải nhận cả chục tham số.
- **Xong khi:** không class giả nào còn method chỉ để ném `UnsupportedOperationException`; `PricingService`, `OrderService`, `ReportService` dùng hết mọi method của interface về đơn hàng mà nó nhận.
- **Tài liệu:** mục 5.2.3, 6.5.5.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/05-S4-interface-segregation.md`](../learning/05-S4-interface-segregation.md)
