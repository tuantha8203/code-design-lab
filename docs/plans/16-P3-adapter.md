# P3. Adapter

> **Nhóm:** Design pattern · **Thứ tự làm:** 16/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/16-P3-adapter.md](../learning/16-P3-adapter.md)  
> Trước: [P7. Strategy](15-P7-strategy.md) · Sau: [S3. Liskov Substitution](17-S3-liskov-substitution.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** dịch interface của bên thứ ba sang interface do mình định nghĩa.
- **Chỗ áp dụng:** `QuickPayAdapter implements PaymentGateway`. Adapter đổi mã lỗi của QuickPay thành lỗi của code-design-lab, đổi callback thành kết quả trả về.
- **Nỗi đau:** CR5.
- **Việc làm:** giả lập một `QuickPayClient` có API lạ, rồi viết adapter cho nó. Cho `FakePay` cũng đi qua adapter riêng.
- **Không nên dùng khi:** bên kia vốn đã khớp interface của mình.
- **Xong khi:** code checkout không import class nào của QuickPay.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR5 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/16-P3-adapter.md`](../learning/16-P3-adapter.md)
