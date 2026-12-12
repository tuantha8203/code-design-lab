# P2. Builder

> **Nhóm:** Design pattern · **Thứ tự làm:** 6/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/06-P2-builder.md](../learning/06-P2-builder.md)  
> Trước: [S4. Interface Segregation](05-S4-interface-segregation.md) · Sau: [F3. Hàm thuần: functional core, imperative shell](07-F3-ham-thuan-functional-core-imperative-shell.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** dựng một object nhiều phần từng bước, với giá trị mặc định hợp lý.
- **Chỗ áp dụng:** dữ liệu test: `anOrder().withLine("SKU1", 2).withCoupon("SALE10").build()`.
- **Nỗi đau:** CR4. Mỗi test tốn khoảng 30 dòng chuẩn bị dữ liệu.
- **Việc làm:** builder cho `Order`, `Coupon`, `Customer` trong code test; `build()` vẫn đi qua constructor nên invariant vẫn được kiểm tra.
- **Không nên dùng khi:** object chỉ 2–3 field; một `record` là đủ.
- **Xong khi:** phần chuẩn bị dữ liệu của mỗi test không quá 5 dòng.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/06-P2-builder.md`](../learning/06-P2-builder.md)
