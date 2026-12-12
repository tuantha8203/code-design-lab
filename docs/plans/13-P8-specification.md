# P8. Specification

> **Nhóm:** Design pattern · **Thứ tự làm:** 13/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/13-P8-specification.md](../learning/13-P8-specification.md)  
> Trước: [P4. Composite](12-P4-composite.md) · Sau: [P9. Chain of Responsibility](14-P9-chain-of-responsibility.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** mỗi điều kiện nghiệp vụ là một object, ghép được bằng `and`, `or`, `not`.
- **Chỗ áp dụng:** `NotExpired`, `MinOrderValue`, `FirstUseByCustomer`, `HasRemainingUses`.
- **Nỗi đau:** CR3. Điều kiện áp mã rải rác, không tái dùng được.
- **Việc làm:** điều kiện của một mã là `notExpired.and(minOrder(200_000)).and(firstUse)`. Trả về đủ mọi lý do không thỏa. Tái dùng cho chức năng "mã nào áp được cho giỏ này".
- **Không nên dùng khi:** chỉ có 1–2 điều kiện cố định.
- **Xong khi:** thêm điều kiện mới chỉ là thêm một class.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR3 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/13-P8-specification.md`](../learning/13-P8-specification.md)
