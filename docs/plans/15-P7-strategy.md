# P7. Strategy

> **Nhóm:** Design pattern · **Thứ tự làm:** 15/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/15-P7-strategy.md](../learning/15-P7-strategy.md)  
> Trước: [P9. Chain of Responsibility](14-P9-chain-of-responsibility.md) · Sau: [P3. Adapter](16-P3-adapter.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** một họ thuật toán thay thế được cho nhau, chọn lúc chạy.
- **Chỗ áp dụng:** phí ship, hiện là hằng số 30.000đ trong `PriceCalculator`. Khách chọn cách giao cho giỏ hàng.
- **Nỗi đau:** CR10. Bản thô gom luật vào `ShippingFee`, nhưng trong đó ba hàm cùng `if` theo tên cách giao. Thêm một cách giao là sửa cả ba, và cách cần cân nặng thì phải đổi luôn chữ ký hàm.
- **Việc làm:**
  1. Dọn đường: `Order` giữ một `PriceBreakdown` thay cho bốn `Money` rời, từ 10 còn 7 tham số. Không đổi hành vi.
  2. Interface `ShippingMethod` trong `model`: `name()`, `fee(lines)`, `feeWithFreeShip(fee)`. Đưa phí 30.000đ hiện tại vào `StandardShipping`. `Discount.apply` nhận thêm cách giao, để `FreeShippingDiscount` hỏi chính `ShippingMethod` thay vì tự `if`. Không đổi hành vi.
  3. Làm CR10: `ExpressShipping`, `StorePickup`, một chỗ đổi tên thành object, lệnh `cart shipping`, migration `V8` (bảng `cart_shipping_methods`, cột `orders.shipping_method`). Khách chưa chọn thì dùng `STANDARD`; checkout xong thì về lại `STANDARD`.
- **Đổi so với bản đầu của plan:** bỏ luật "đơn từ 500.000đ giảm 50% phí", vì CR10 không yêu cầu.
- **Test của CR10:** 10 test mới ở bản thô. Viết lại `orderRemembersMethod` để đọc thẳng từ database, vì chưa có `report export json` (CR9). Không có test JSON nào phải sửa.
- **So với S2:** cấu trúc như nhau. Ở S2 loại mã đến từ dữ liệu của mã và có thể không có; ở đây khách chọn, và luôn có đúng một cách giao.
- **Không nên dùng khi:** chỉ có một cách tính. Vì vậy trước CR10, một hằng số là đúng.
- **Xong khi:** `PriceCalculator`, `FreeShippingDiscount` và `checkout` không nhắc tên cách giao nào; thêm một cách giao mới chỉ chạm class mới và chỗ đổi tên thành object.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR10 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/15-P7-strategy.md`](../learning/15-P7-strategy.md)
