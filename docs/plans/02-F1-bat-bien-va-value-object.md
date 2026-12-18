# F1. Bất biến và value object

> **Nhóm:** OOP và FP · **Thứ tự làm:** 2/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/02-F1-bat-bien-va-value-object.md](../learning/02-F1-bat-bien-va-value-object.md)  
> Trước: [NT1. Lưới an toàn](01-NT1-luoi-an-toan.md) · Sau: [S1. Single Responsibility](03-S1-single-responsibility.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** encapsulation (OOP) và immutability (FP) cùng bảo vệ một thứ: trạng thái luôn hợp lệ. Aliasing. Tell, Don't Ask.
- **Chỗ áp dụng:** `Money`, `Quantity`, `CouponCode`, `Order`.
- **Nỗi đau** (mục 1 của [NOTES.md](../../NOTES.md)):
    - Tiền là `long` trần: không có gì nói đây là VND, không có gì chặn số âm.
    - `Order` có setter public cho mọi field, nên code nào cũng sửa được. Hiện chỉ có một chỗ gọi: `order.setId(orderId)` trong `OrderService.checkout`, vì đơn được tạo với id `0` ("chưa lưu") rồi mới gán id thật.
- **Chuẩn bị:** `Order` hiện không chứa dòng hàng; `OrderLine` được lưu riêng qua `OrderRepository.insertLine`. Thêm danh sách `OrderLine` vào `Order` trước khi tách hai nhánh, để `addLine` / `withLine` và bài tập so sánh có chỗ áp dụng.
- **Phương án OOP:** class có field `private`, không setter; `Order.addLine(...)` tự kiểm tra invariant.
- **Phương án FP:** `record` bất biến; `order.withLine(...)` trả về `Order` mới.
- **Bài tập so sánh:** cho hai đơn dùng chung một danh sách dòng hàng rồi sửa một đơn. Xem bug aliasing xuất hiện ở phương án nào.
- **Xong khi:** `Money` không thể mang giá trị âm hay số lẻ; `Order` không còn setter public; có ADR.
- **Tài liệu:** mục 5 (aliasing, bốn tính chất của OOP).

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/02-F1-bat-bien-va-value-object.md`](../learning/02-F1-bat-bien-va-value-object.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F1
