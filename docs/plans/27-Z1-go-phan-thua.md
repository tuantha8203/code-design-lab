# Z1. Gỡ phần thừa

> **Nhóm:** Plan cuối · **Thứ tự làm:** 27/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/27-Z1-go-phan-thua.md](../learning/27-Z1-go-phan-thua.md)  
> Trước: [P13. Command (tùy chọn)](26-P13-command-tuy-chon.md)

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** over-engineering cũng là accidental complexity. Mỗi abstraction phải trả được cái giá của nó.
- **Chỗ áp dụng:** toàn bộ code sau 26 plan: 119 file, khoảng 4.100 dòng code chính, 18 interface.
- **Cách rà soát:** interface chỉ có một class cài đặt và test cũng không cài bản nào; pattern không gắn với nỗi đau nào trong nhật ký;
  code không ai gọi.
- **Kết quả và quyết định:**

| Ứng viên | Tình trạng | Quyết định |
|---|---|---|
| `OrderHistory` | 1 hàm, 1 bản cài đặt, 1 nơi dùng | Gỡ, thay bằng một hàm do `Main` truyền vào `FirstOrderLimitRule` |
| Các hàm `set...` và constructor rỗng của `Product` | Không ai gọi | Gỡ, field thành `final` |
| Cột `orders.coupon_code` | Không ai đọc hay ghi từ CR3, `V6` đã chép dữ liệu sang `order_coupons` | Gỡ bằng migration `V11` |
| `CustomerRepository` | 4 hàm, 1 bản cài đặt, 3 nơi dùng | Giữ: ngăn `service` phụ thuộc vào JDBC |
| `UndoHistory` | Chỉ `PriceService` dùng | Giữ: test được riêng, không biết gì về giá |
| `RetryingRefund`, `RetryingNotifier`, `RetryingPaymentGateway` | Ba class gần giống nhau | Giữ: ADR 05, phần chung đã ở `Retry` |
| 9 file test so sánh, khoảng 1.750 dòng | Không kiểm tra code thật | Giữ: tài liệu học, ADR và learning dẫn tới |

- **Đã gỡ hoặc từ chối từ trước:** State pattern (F7), Template Method (P12), `CheckoutService` (P6).
- **Việc làm:**
  1. Gỡ `OrderHistory` và code chết trong `Product`.
  2. Thêm `V11` xóa cột `orders.coupon_code`. Xóa hẳn dữ liệu của cột, nên `V11` tự dừng nếu còn mã chưa có trong
     `order_coupons`, và có test cho cả hai trường hợp.
  3. Không đổi hành vi: golden không đổi.
- **Xong khi:** gỡ được ít nhất một pattern hoặc interface thừa và giải thích được vì sao nó thừa.
- **Tài liệu:** mục 1 (over-engineering), mục 9.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/27-Z1-go-phan-thua.md`](../learning/27-Z1-go-phan-thua.md)
