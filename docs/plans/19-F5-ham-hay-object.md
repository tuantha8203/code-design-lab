# F5. Hàm hay object

> **Nhóm:** OOP và FP · **Thứ tự làm:** 19/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/19-F5-ham-hay-object.md](../learning/19-F5-ham-hay-object.md)  
> Trước: [P5. Decorator](18-P5-decorator.md) · Sau: [P10. State](20-P10-state.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** trong ngôn ngữ có lambda, nhiều pattern chỉ là một hàm. Higher-order function.
- **Chỗ áp dụng:** ba chỗ, mỗi chỗ có hình dạng khác nhau:
  - `ShippingMethod` (P7): 3 hàm đi cùng nhau.
  - `RetryingPaymentGateway` (P5): một vòng lặp dính vào `PaymentGateway`, nên SMS sau này không dùng lại được.
  - `CheckoutRule` (P9): đúng một hàm, nên đã nhận được lambda mà không phải sửa gì.
- **Phương án OOP:** giữ các class hiện tại.
- **Phương án FP:** phí ship là `Map` từ tên sang hàm; thử lại là hàm `retry(maxAttempts, shouldRetry, call)`; luật đặt hàng là lambda.
- **Vì sao không dùng đúng `Map<ShippingMethod, Function<Order, Money>>` và `withRetry(3, gateway::charge)` như bản đầu của plan:** một hàm tính phí không chứa được luật `FREESHIP` của từng cách giao, và `gateway::charge` làm mất tên cổng mà log cần.
- **Bài tập so sánh:** trong một file test, với class rút gọn (thay cho hai nhánh git, như F2 và F4):
  1. "Phí ship nhanh khác nhau theo khu vực, đọc từ bảng cấu hình" trên cả hai cách. Code thật chưa có khái niệm khu vực nên không thêm vào.
  2. Thử lại cho kênh thứ hai có kiểu kết quả khác (SMS) trên cả hai cách.
  3. Một luật đặt hàng viết bằng class và bằng lambda.
- **Xong khi:** ADR trả lời được: khi nào một biến thể đáng thành class (có cấu hình, trạng thái, nhiều method, cần tên riêng), khi nào một hàm là đủ.
- **Tài liệu:** mục 5, mục 6.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/19-F5-ham-hay-object.md`](../learning/19-F5-ham-hay-object.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F5
