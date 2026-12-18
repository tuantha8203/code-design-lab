# P5. Decorator

> **Nhóm:** Design pattern · **Thứ tự làm:** 18/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/18-P5-decorator.md](../learning/18-P5-decorator.md)  
> Trước: [S3. Liskov Substitution](17-S3-liskov-substitution.md) · Sau: [F5. Hàm hay object](19-F5-ham-hay-object.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** bọc thêm hành vi quanh một object có cùng interface, không sửa object gốc.
- **Chỗ áp dụng:** `PaymentGateway` (log, thử lại), `Notifier` (log), `ProductRepository` (cache, đếm truy vấn).
- **Nỗi đau:** CR8. Bản thô sửa 35 chỗ, nhiều nhất trong 13 CR; `PaymentService` làm 4 việc; vòng thử lại có 2 bản; định dạng dòng log nằm ở 3 class.
- **Việc làm:**
  1. `charge` trả về enum `PaymentResult { OK, DECLINED, DOWN }` thay cho `boolean`, vì "bị từ chối" thì dừng còn "lỗi tạm thời" thì thử lại. Không đổi hành vi.
  2. Sửa hợp đồng của `PaymentGateway` viết ở S3: cùng một `paymentRef` là cùng một lần thanh toán, chỉ được dùng lại để thử lại. `PaymentService` vẫn sinh mã một lần cho mỗi lần `pay`.
  3. Log và thử lại: `CallLog`, `LoggingPaymentGateway`, `RetryingPaymentGateway`, `LoggingNotifier`; lệnh `log show` và `payment set down <n>` (QuickPay: mã `91`). Ghép trong `Main`, mỗi cổng là `Retrying(Logging(cổng))`.
  4. Cache: `CachingProductRepository` bọc `CountingProductRepository` bọc `JdbcProductRepository`; lệnh `stats product-queries` và `stats reset`. Mọi hàm ghi đều xóa cache của SKU đó, kể cả `updateMaxPerOrder` của CR11.
- **Thứ tự bọc:** CR8 đòi mỗi lần thử một dòng log, nên log phải nằm trong, thử lại nằm ngoài. Viết test cho cả hai thứ tự để thấy khác biệt.
- **Phạm vi CR8 ở nhánh này:** chưa có SMS (CR6) và hoàn tiền (CR7), nên chỉ làm `PAY`, `EMAIL` và cache. Khi làm hai CR đó thì bọc thêm.
- **Chưa giải quyết được:** SDK QuickPay bản thử không kiểm tra trùng mã, nên test không chứng minh được là khách không bị trừ tiền hai lần.
- **So với Adapter:** Adapter đổi interface và giữ hành vi; Decorator giữ interface và thêm hành vi.
- **Không nên dùng khi:** chỉ một chỗ gọi và chỉ một hành vi thêm.
- **Xong khi:** `FakePayGateway`, `QuickPayAdapter`, `JdbcProductRepository`, `PaymentService` và `OrderService` không có dòng log, retry hay cache nào; các decorator qua được contract test.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR8 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/18-P5-decorator.md`](../learning/18-P5-decorator.md)
