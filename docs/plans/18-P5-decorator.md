# P5. Decorator

> **Nhóm:** Design pattern · **Thứ tự làm:** 18/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/18-P5-decorator.md](../learning/18-P5-decorator.md)  
> Trước: [S3. Liskov Substitution](17-S3-liskov-substitution.md) · Sau: [F5. Hàm hay object](19-F5-ham-hay-object.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** bọc thêm hành vi quanh một object có cùng interface, không sửa object gốc.
- **Chỗ áp dụng:** `LoggingPaymentGateway`, `RetryingPaymentGateway`, `CachingProductCatalog`.
- **Nỗi đau:** CR8.
- **Việc làm:** ghép trong `Main`: `new LoggingPaymentGateway(new RetryingPaymentGateway(new QuickPayAdapter(...)))`. Thử đổi thứ tự bọc và quan sát log khác đi thế nào.
- **Không nên dùng khi:** chỉ một chỗ gọi và chỉ một hành vi thêm.
- **Xong khi:** code nghiệp vụ không còn dòng log hay retry nào.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR8 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/18-P5-decorator.md`](../learning/18-P5-decorator.md)
