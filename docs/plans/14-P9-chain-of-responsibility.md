# P9. Chain of Responsibility

> **Nhóm:** Design pattern · **Thứ tự làm:** 14/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/14-P9-chain-of-responsibility.md](../learning/14-P9-chain-of-responsibility.md)  
> Trước: [P8. Specification](13-P8-specification.md) · Sau: [P7. Strategy](15-P7-strategy.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** yêu cầu đi qua một chuỗi handler; mỗi handler cho qua, chặn lại, hoặc xử lý.
- **Chỗ áp dụng:** các kiểm tra trước khi trừ tiền trong `OrderService.checkout`. Hiện có giỏ rỗng và hết hàng, CR11 thêm bốn luật: bảo trì, khách bị khóa, giới hạn số lượng theo sản phẩm, đơn đầu tiên không quá 3.000.000đ.
- **Nỗi đau:** CR11. Bản thô gọi luật ở ba chỗ nằm rải trong `checkout`, không nơi nào thấy được cả thứ tự, và mỗi luật mới lại phải sửa `checkout`.
- **Thứ tự phải giữ:** `SHOP_CLOSED` → `CART_EMPTY` → `CUSTOMER_BLOCKED` → `QUANTITY_LIMIT_EXCEEDED` → `OUT_OF_STOCK` → luật mã giảm giá → `FIRST_ORDER_LIMIT` → thanh toán.
- **Việc làm:**
  1. Hạ giá `SKU-DONG` trong kịch bản golden để đơn 10 không quá 3.000.000đ, rồi cập nhật file mẫu. Đơn này là đơn đầu tiên của khách `hai`, nên luật mới sẽ chặn nó. Làm thành một bước riêng, trước khi đụng tới code.
  2. Interface `CheckoutRule<T>` với một hàm `check(T)`. Chuyển hai kiểm tra có sẵn thành luật. Không đổi hành vi.
  3. Hai chuỗi, ghép trong `Main`: chuỗi trước khi tính giá nhận khách và giỏ, chuỗi sau khi tính giá nhận thêm tổng tiền. Một chuỗi duy nhất thì các luật đầu sẽ thấy tổng tiền rỗng.
  4. Làm CR11: bốn luật mới, migration `V7` (bảng `customers` có tên và cờ khóa, cột `products.max_per_order`), các lệnh `shop maintenance`, `customer block` / `unblock`, `product limit`. Cờ bảo trì nằm trong object riêng, không nằm trong `OrderService`.
- **Test của CR11 (16 cái ở bản thô):**
    - 11 cái dùng nguyên (một cái bỏ dòng kiểm tra điểm thưởng).
    - Viết lại 2: `failedCheckDoesNotCallPayment` thành unit test (chưa có lệnh `log show` của CR8); `firstOrderExactlyAtLimit` dùng giá 2.970.000đ cộng phí ship (chưa có `PICKUP` của CR10).
    - Bỏ 3, vì thiếu tính năng: điểm thưởng (CR6), hủy đơn (CR7), cache (CR8).
- **`cart show` không chạy các luật này:** nó trả lời "bao nhiêu tiền", còn `checkout` trả lời thêm "có được đặt không".
- **So với P8:** Specification gom mọi lý do và ghép logic tự do; Chain of Responsibility có thứ tự và dừng ở lỗi đầu tiên.
- **Lưu ý:** `V7` trùng số nhưng khác nội dung với nhánh `naive-cr`, nên từ đây hai nhánh không dùng chung một database dev được.
- **Không nên dùng khi:** chuỗi chỉ có 2 bước cố định; `if` là đủ.
- **Xong khi:** thêm một luật không sửa `checkout`; đổi thứ tự chỉ sửa danh sách trong `Main`.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR11 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/14-P9-chain-of-responsibility.md`](../learning/14-P9-chain-of-responsibility.md)
