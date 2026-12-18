# ADR 05. Giữ class cho phí ship, thử lại và luật đặt hàng

> **Plan:** [F5. Hàm hay object](../plans/19-F5-ham-hay-object.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận

## Bối cảnh

Sau P5, P7 và P9, code có nhiều class nhỏ. Vài class gần như chỉ bọc một hàm (`CartNotEmptyRule`), và vòng lặp của
`RetryingPaymentGateway` gắn với `PaymentGateway` nên kênh khác không dùng lại được.

## Các phương án

So sánh trong `FunctionOrObjectTest`.

| | OOP: class | FP: hàm |
|---|---|---|
| Phí ship theo khu vực, đọc từ bảng | Gọn, bảng phí là field | Gọn, hàm nhớ bảng phí |
| Thêm cách giao mà quên luật `FREESHIP` | Không biên dịch được | `NullPointerException` lúc chạy |
| Thử lại cho thanh toán và SMS | 2 lớp bọc, 2 vòng lặp | 1 hàm `retry` |
| Luật "giỏ không rỗng" | 14 dòng, có tên | 5 dòng, không có tên |

## Quyết định

Giữ **class** ở cả ba chỗ. Code thật không đổi.

- `ShippingMethod`: ba hàm `name`, `fee`, `feeWithFreeShip` phải đi cùng nhau.
- `RetryingPaymentGateway`: mới có một chỗ cần thử lại. Khi có chỗ thứ hai thì tách vòng lặp thành hàm `retry`, lớp bọc vẫn giữ để
  người gọi không biết có thử lại.
- `CheckoutRule`: 5 trên 6 luật cần repository, trạng thái hoặc con số giới hạn. Giữ cùng một kiểu cho dễ tìm.

Câu hỏi để chọn lần sau, có một câu "có" thì dùng class:

1. Có từ hai hàm phải đi cùng nhau không?
2. Có trạng thái thay đổi giữa các lần gọi không? (`LoggingPaymentGateway` có: `lastRef`, `attempt`)
3. Có cần tên để tìm, so sánh, hoặc hiện ra khi lỗi không?

Cả ba đều "không" thì một hàm là đủ. Chỉ có cấu hình mà không có trạng thái thì chưa đủ lý do để tạo class, vì hàm cũng nhớ
được cấu hình.

## Cái giá

- Luật một dòng vẫn tốn cả một file.
- Vòng lặp thử lại sẽ bị chép lại nếu người làm kênh thứ hai không đọc ADR này.

## Khi nào xem lại

- Có kênh thứ hai cần thử lại, ví dụ SMS (CR6) hoặc hoàn tiền (CR7).
- Có nhiều luật đặt hàng chỉ một dòng và không cần gì từ bên ngoài.

## Cập nhật

- 2026-12-18, plan P10: hoàn tiền là chỗ thứ hai cần thử lại, nên vòng lặp đã tách thành hàm `Retry.whileDown`. Nó chỉ nhận
  `PaymentResult`, vì cả hai chỗ dùng đều trả về kiểu đó. SMS có kiểu kết quả khác thì lúc đó mới cần viết tổng quát hơn.
- 2026-12-18, plan P11: gửi SMS là chỗ thứ ba và có kiểu kết quả `boolean`, nên hàm được viết tổng quát thành
  `Retry.whileFailing(failed, call)`. Các lớp bọc vẫn giữ nguyên.
