# P10. State

> **Nhóm:** Design pattern · **Thứ tự làm:** 20/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/20-P10-state.md](../learning/20-P10-state.md)  
> Trước: [F5. Hàm hay object](19-F5-ham-hay-object.md) · Sau: [F7. Mô hình hóa trạng thái bằng kiểu](21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** hành vi phụ thuộc trạng thái được đặt vào object trạng thái.
- **Chỗ áp dụng:** `NewState`, `PaidState`, `ShippingState`, `CompletedState`, `CancelledState`; mỗi class tự trả lời `pay()`, `ship()`, `cancel()`.
- **Nỗi đau:** CR7.
- **Việc làm:** chuyển trạng thái sai trả lỗi rõ ràng; hủy một đơn đã thanh toán thì gọi hoàn tiền. Sau plan này làm F7 trên cùng chỗ code.
- **Không nên dùng khi:** chỉ 2–3 trạng thái và ít hành vi; `enum` là đủ.
- **Xong khi:** không còn `if (status.equals(...))` bên ngoài các class trạng thái.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR7 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/20-P10-state.md`](../learning/20-P10-state.md)
