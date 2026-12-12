# P7. Strategy

> **Nhóm:** Design pattern · **Thứ tự làm:** 15/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/15-P7-strategy.md](../learning/15-P7-strategy.md)  
> Trước: [P9. Chain of Responsibility](14-P9-chain-of-responsibility.md) · Sau: [P3. Adapter](16-P3-adapter.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** một họ thuật toán thay thế được cho nhau, chọn lúc chạy.
- **Chỗ áp dụng:** `ShippingFeePolicy` với `Standard`, `Express`, `StorePickup`; khách chọn khi checkout.
- **Nỗi đau:** CR10.
- **Việc làm:** map từ phương thức giao sang policy. Quy tắc "đơn từ 500.000đ giảm 50% phí" nằm trong `Standard`. So với S2: ở S2 loại mã đến từ dữ liệu, ở đây người dùng chọn thuật toán.
- **Không nên dùng khi:** chỉ có một cách tính.
- **Xong khi:** thêm phương thức giao mới không phải sửa checkout.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR10 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/15-P7-strategy.md`](../learning/15-P7-strategy.md)
