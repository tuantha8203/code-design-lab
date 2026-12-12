# S2. Open/Closed

> **Nhóm:** SOLID · **Thứ tự làm:** 9/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/09-S2-open-closed.md](../learning/09-S2-open-closed.md)  
> Trước: [F4. Exception hay Result](08-F4-exception-hay-result.md) · Sau: [P1. Factory](10-P1-factory.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** thêm hành vi mới bằng cách thêm code, không sửa code cũ. Chỉ "mở" được theo một chiều thay đổi.
- **Chỗ áp dụng:** các loại mã giảm giá.
- **Nỗi đau:** CR1. Thêm một loại mã phải sửa `switch` ở 3 nơi.
- **Việc làm:** thay `switch (coupon.type)` bằng interface `Discount` có method `apply(Order) → Money`, mỗi loại một class: `PercentDiscount`, `FixedDiscount`. Làm lại CR1: thêm `FreeShippingDiscount`, `BuyXGetYDiscount` mà không sửa phần tính giá.
- **Bẫy:** dựng sẵn điểm mở rộng cho thứ chưa ai yêu cầu, ví dụ interface cho thuế khi chỉ có một mức thuế.
- **Xong khi:** thêm một loại mã mới chạm tối đa 2 file: class mới và chỗ đăng ký trong Factory (plan P1).
- **Tài liệu:** mục 5.2.3, 5.4.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR1 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/09-S2-open-closed.md`](../learning/09-S2-open-closed.md)
