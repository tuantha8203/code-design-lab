# P3. Adapter

> **Nhóm:** Design pattern · **Thứ tự làm:** 16/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/16-P3-adapter.md](../learning/16-P3-adapter.md)  
> Trước: [P7. Strategy](15-P7-strategy.md) · Sau: [S3. Liskov Substitution](17-S3-liskov-substitution.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** dịch interface của bên thứ ba sang interface do mình định nghĩa.
- **Chỗ áp dụng:** `PaymentService`, nơi `checkout` gọi để trừ tiền.
- **Nỗi đau:** CR5. QuickPay đòi mã đơn, báo kết quả bằng callback và mã số, và ném exception với số tiền 0đ. Bản thô nhét hết vào `PaymentService` bằng `if` theo tên cổng.
- **Việc làm:**
  1. Interface `PaymentGateway` trong `service`, viết theo thứ `checkout` cần: `name()`, `charge(paymentRef, amount) → boolean`. Cổng giả lập hiện tại thành `FakePayGateway`. `PaymentService` giữ danh sách cổng và cổng đang chọn. Không đổi hành vi.
  2. Thêm SDK `QuickPayClient`, `QuickPayResult` của CR5, coi như code bên thứ ba, không sửa. Viết `QuickPayAdapter implements PaymentGateway` trong `infra`: callback, mã 0 và 51 chỉ nằm ở đây.
  3. Làm CR5: lệnh `payment gateway <tên>`, luật đơn 0đ, 6 test.
- **`FakePay` không cần adapter:** nó là code của mình, nên cài thẳng `PaymentGateway`.
- **Luật đơn 0đ nằm ở `PaymentService`,** không nằm trong adapter, vì nó là luật của shop và áp dụng cho mọi cổng.
- **Giả lập kết quả** (`payment set ok|fail|random`) là interface riêng `PaymentSimulator`. `PaymentGateway` không biết tới nó. Chế độ áp dụng cho mọi cổng, nên đổi cổng không làm mất chế độ đang đặt.
- **Thêm so với CR5:** tên cổng không tồn tại thì báo `PAYMENT_GATEWAY_NOT_FOUND`. Bản thô lặng lẽ dùng FakePay.
- **Không làm:** lý do thất bại chi tiết và mã giao dịch. CR5 chỉ cần `PAYMENT_FAILED`.
- **So với P7:** Strategy tự chứa luật; Adapter chỉ dịch cho một thứ có sẵn mà ta không sửa được.
- **Không nên dùng khi:** bên kia vốn đã khớp interface của mình.
- **Xong khi:** ngoài `QuickPayAdapter` và `Main`, không file nào import class của QuickPay; thêm cổng thứ ba không phải sửa `PaymentService`.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR5 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/16-P3-adapter.md`](../learning/16-P3-adapter.md)
