# S3. Liskov Substitution

> **Nhóm:** SOLID · **Thứ tự làm:** 17/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/17-S3-liskov-substitution.md](../learning/17-S3-liskov-substitution.md)  
> Trước: [P3. Adapter](16-P3-adapter.md) · Sau: [P5. Decorator](18-P5-decorator.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** kiểu con phải giữ đúng hợp đồng của kiểu cha: không đòi đầu vào chặt hơn, không trả kết quả lỏng hơn, không ném lỗi người gọi không ngờ tới.
- **Chỗ áp dụng:** `FakePayAdapter` và `QuickPayAdapter` sau interface `PaymentGateway` (làm sau plan P3). Chỗ thứ hai: `JdbcCouponRepository` và bản in-memory.
- **Nỗi đau:** CR5. Một cổng ném exception, cổng kia trả mã lỗi, nên checkout phải kiểm tra `instanceof`.
- **Việc làm:**
  1. Viết hợp đồng của `PaymentGateway` thành comment: tiền tính bằng đơn vị gì, lỗi báo thế nào, gọi hai lần cùng mã giao dịch thì chuyện gì xảy ra.
  2. Viết một bộ contract test trừu tượng, chạy chung cho mọi implementation, kể cả bản fake dùng trong test.
  3. Làm tương tự cho `CouponRepository`.
- **Thử để thấy:** cho `QuickPayAdapter.refund()` ném `UnsupportedOperationException` rồi xem chỗ gọi vỡ thế nào. Cách sửa là quay lại ý của S4: tách `Refundable` thành interface riêng.
- **Xong khi:** contract test xanh cho mọi implementation; checkout không còn `instanceof` hay kiểm tra tên cổng.
- **Tài liệu:** mục 5.2.3.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR5 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/17-S3-liskov-substitution.md`](../learning/17-S3-liskov-substitution.md)
