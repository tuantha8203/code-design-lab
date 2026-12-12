# P4. Composite

> **Nhóm:** Design pattern · **Thứ tự làm:** 12/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/12-P4-composite.md](../learning/12-P4-composite.md)  
> Trước: [F2. Mở rộng theo kiểu hay theo thao tác](11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md) · Sau: [P8. Specification](13-P8-specification.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** một nhóm object được dùng giống hệt một object.
- **Chỗ áp dụng:** `CombinedDiscount implements Discount`, chứa danh sách `Discount` và áp theo thứ tự.
- **Nỗi đau:** CR3.
- **Việc làm:** quy tắc "tối đa một mã giảm tiền và một mã ship" nằm ở chỗ tạo `CombinedDiscount`, không nằm trong phần tính giá.
- **Không nên dùng khi:** không bao giờ có nhiều phần tử.
- **Xong khi:** phần tính giá không phân biệt đơn có một mã hay nhiều mã.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR3 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/12-P4-composite.md`](../learning/12-P4-composite.md)
