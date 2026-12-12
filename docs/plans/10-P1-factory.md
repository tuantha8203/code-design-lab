# P1. Factory

> **Nhóm:** Design pattern · **Thứ tự làm:** 10/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/10-P1-factory.md](../learning/10-P1-factory.md)  
> Trước: [S2. Open/Closed](09-S2-open-closed.md) · Sau: [F2. Mở rộng theo kiểu hay theo thao tác](11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** gom việc chọn và tạo đúng class vào một chỗ.
- **Chỗ áp dụng:** `DiscountFactory.from(couponRow)` đọc cột `type` và trả về đúng loại `Discount`.
- **Nỗi đau:** CR1. Lệnh `new` đúng class nằm rải rác, chuỗi `"PERCENT"` xuất hiện ở nhiều file.
- **Việc làm:** một map từ `type` sang hàm tạo; gặp `type` lạ thì báo lỗi rõ ràng.
- **Không nên dùng khi:** chỉ có một class để tạo; `new` là đủ.
- **Xong khi:** chỉ Factory biết các chuỗi `type`.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR1 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/10-P1-factory.md`](../learning/10-P1-factory.md)
