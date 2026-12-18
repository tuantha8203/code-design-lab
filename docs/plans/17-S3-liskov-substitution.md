# S3. Liskov Substitution

> **Nhóm:** SOLID · **Thứ tự làm:** 17/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/17-S3-liskov-substitution.md](../learning/17-S3-liskov-substitution.md)  
> Trước: [P3. Adapter](16-P3-adapter.md) · Sau: [P5. Decorator](18-P5-decorator.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** kiểu con phải giữ đúng hợp đồng của kiểu cha: không đòi đầu vào chặt hơn, không trả kết quả lỏng hơn, không ném lỗi người gọi không ngờ tới.
- **Chỗ áp dụng:** `FakePayGateway`, `QuickPayAdapter` và `RecordingPaymentGateway` sau interface `PaymentGateway`; `JdbcCouponRepository` và `InMemoryCouponRepository` sau interface `CouponRepository`.
- **Nỗi đau:**
  - CR5: hai cổng khác nhau với số tiền 0đ. Giờ lời hứa "amount luôn lớn hơn 0" mới chỉ là comment, chưa có gì kiểm tra.
  - Thêm trùng mã giảm giá: bản JDBC ném `RepositoryException`, bản in-memory lặng lẽ ghi đè. Unit test chạy trên bản in-memory nên không thấy lỗi này.
- **Việc làm:**
  1. Viết rõ hợp đồng trong comment của `PaymentGateway`: đơn vị tiền, đầu vào hợp lệ, cách báo bị từ chối, và người gọi phải dùng `paymentRef` mới cho mỗi lần gọi (gọi lại cùng mã có thể bị trừ tiền hai lần). Làm tương tự cho `CouponRepository`.
  2. Contract test trừu tượng `PaymentGatewayContract`, chạy cho cả ba cổng.
  3. Contract test trừu tượng `CouponRepositoryContract`, chạy cho cả hai bản. Test trùng mã đỏ ở bản in-memory trước, rồi mới sửa bản đó. Bản JDBC dùng schema riêng `contract`.
- **Thử để thấy:** trong một file test riêng, với class rút gọn: cổng không hoàn tiền được mà `refund()` ném `UnsupportedOperationException` thì chỗ gọi vỡ thế nào, và tách `Refundable` (ý của S4) sửa ra sao. Code thật chưa có `refund` (CR7) nên không thêm vào.
- **Không làm lại CR5:** đã làm ở P3. Code cũng chưa từng có `instanceof` để gỡ.
- **Không nên dùng khi:** interface chỉ có một implementation và không có bản giả.
- **Xong khi:** contract test xanh cho mọi implementation, và trong bộ test chung không có `if` theo class nào.
- **Tài liệu:** mục 5.2.3.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] CR5 đã làm lại ở P3; số liệu nằm trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/17-S3-liskov-substitution.md`](../learning/17-S3-liskov-substitution.md)
