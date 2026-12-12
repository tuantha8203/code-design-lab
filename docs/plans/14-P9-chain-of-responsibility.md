# P9. Chain of Responsibility

> **Nhóm:** Design pattern · **Thứ tự làm:** 14/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/14-P9-chain-of-responsibility.md](../learning/14-P9-chain-of-responsibility.md)  
> Trước: [P8. Specification](13-P8-specification.md) · Sau: [P7. Strategy](15-P7-strategy.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** yêu cầu đi qua một chuỗi handler; mỗi handler cho qua, chặn lại, hoặc xử lý.
- **Chỗ áp dụng:** kiểm tra trước checkout: `StockCheck → CustomerNotBlocked → PromoQuantityLimit`.
- **Nỗi đau:** CR11.
- **Việc làm:** mỗi handler một class, chuỗi được ghép trong `Main`, dừng ở lỗi đầu tiên. So với P8: Specification gom mọi lý do và ghép logic tự do; Chain of Responsibility có thứ tự và dừng sớm.
- **Không nên dùng khi:** chuỗi chỉ có 2 bước cố định; `if` là đủ.
- **Xong khi:** thêm một bước kiểm tra không sửa checkout; đổi thứ tự chỉ sửa một dòng.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR11 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/14-P9-chain-of-responsibility.md`](../learning/14-P9-chain-of-responsibility.md)
