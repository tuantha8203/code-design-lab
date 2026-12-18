# P1. Factory

> **Nhóm:** Design pattern · **Thứ tự làm:** 10/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/10-P1-factory.md](../learning/10-P1-factory.md)  
> Trước: [S2. Open/Closed](09-S2-open-closed.md) · Sau: [F2. Mở rộng theo kiểu hay theo thao tác](11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** gom việc chọn và tạo đúng class vào một chỗ.
- **Chỗ áp dụng:** method `discountFor` trong `Coupon`, viết ở plan S2. Nó đã là một factory, plan này hoàn thiện nó.
- **Nỗi đau:** CR1.
    - Loại mã lạ bị bỏ qua trong im lặng. Gõ nhầm `coupon add TET FRESHIP ...` vẫn nhận `OK`, và mã giảm 0 đồng.
    - `Coupon` phải sửa mỗi khi có loại mới, dù thông tin của một mã (hạn dùng, số lượt) không đổi.
- **Việc làm:**
  1. Chuyển `discountFor` sang class `DiscountFactory` trong `model`: `create(type, value, maxDiscount) → Discount`. Không đổi hành vi.
  2. Loại lạ thì ném `IllegalArgumentException`. Đây là thay đổi hành vi có chủ đích: `coupon add` trả `ERROR INVALID_COUPON`. Thêm test và ghi vào hợp đồng lệnh.
- **Giữ `switch`, không dùng map từ `type` sang hàm tạo:** với 4 loại thì hai cách như nhau, `switch` dễ đọc hơn.
- **Dữ liệu cũ:** mã loại lạ đã lưu từ trước sẽ ném lỗi khi đọc lên, khách thấy `INTERNAL_ERROR` thay vì giảm 0 đồng. Chấp nhận: dữ liệu hỏng nên lộ ra.
- **Không nên dùng khi:** chỉ có một class để tạo; `new` là đủ. Ví dụ `Notifier` hiện chỉ có `ConsoleEmailNotifier`.
- **Xong khi:** trong code chính chỉ `DiscountFactory` biết các chuỗi `type`; loại lạ bị từ chối; thêm một loại mã không phải sửa `Coupon`.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Cập nhật số liệu CR1 (đã làm lại ở plan S2): chỗ phải chạm khi thêm loại mã thứ năm
- [x] Hoàn thành file learning [`docs/learning/10-P1-factory.md`](../learning/10-P1-factory.md)
