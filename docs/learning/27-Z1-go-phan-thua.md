# Learning — Z1. Gỡ phần thừa

> **Plan:** [../plans/27-Z1-go-phan-thua.md](../plans/27-Z1-go-phan-thua.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Over-engineering cũng là accidental complexity. Mỗi abstraction phải trả được cái giá của nó.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Vấn đề:** mỗi interface, mỗi pattern là thêm một file để mở và một bước nhảy khi đọc. Nếu nó không làm thay đổi nào rẻ đi thì đó là
  độ phức tạp ta tự thêm vào, bài toán không đòi hỏi.
- **Nó là gì:** bắt từng thứ trả lời "mày đang chữa nỗi đau nào?". Không trả lời được thì gỡ: gộp lại chỗ dùng nó, hoặc xóa.
- **Nó làm loại thay đổi nào rẻ đi:** mọi thay đổi, vì có ít thứ phải đọc và phải sửa theo hơn.
- **Gỡ an toàn nhờ test:** không đổi hành vi thì golden và test đầu-cuối phải giữ nguyên.
- **Bẫy khi dùng quá đà:** đếm số class cài đặt rồi gỡ máy móc; gỡ cả thứ giữ hướng phụ thuộc; gỡ những thứ khó đọc lúc đầu nhưng đang
  chữa một nỗi đau có thật.

**Vì sao `OrderHistory` nên gỡ còn `CustomerRepository` nên giữ?** Cả hai đều có một bản cài đặt và cùng ngăn `service` phụ thuộc vào
`infra`. Khác nhau ở chỗ có cách nào rẻ hơn để giữ được điều đó không. `OrderHistory` chỉ có một hàm và một nơi dùng, nên truyền thẳng một
hàm là đủ, không cần đặt tên thành một file. `CustomerRepository` có bốn hàm đi cùng nhau và ba nơi dùng; thay bằng hàm thì phải truyền lẻ
từng cái, và "nơi lưu khách hàng" không còn là một khái niệm có tên.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file code chính | 119 | 118 |
| Số dòng code chính | 4.085 | 4.060 |
| Số interface | 18 | 17 |
| Interface mà `JdbcOrderRepository` cài đặt | 4 | 3 |
| Field sửa được của `Product` | 5 | 0 |
| Cột không ai dùng trong `orders` | 1 | 0 |
| Số test | 380 | 383 |

## Điều học được (sau khi refactor)

- **Phần thừa ít hơn tôi tưởng, vì đã từ chối nhiều thứ dọc đường:** `CheckoutService` (P6), Template Method (P12), `interface Command`
  (P13), và State pattern bị gỡ ở F7. Không thêm vào thì rẻ hơn gỡ ra.
- **Interface một hàm, một nơi dùng là dấu hiệu rõ nhất.** Một tham số kiểu hàm giữ được cùng hướng phụ thuộc, và test chỉ cần
  `customer -> 0` thay cho một class giả.
- **Đếm số class cài đặt là để tìm ứng viên, không phải để kết luận.** `CustomerRepository` cũng chỉ có một bản cài đặt nhưng đáng giữ.
- **Code chết che mất một tính chất tốt.** Bỏ bốn hàm `set...` không ai gọi thì `Product` thành bất biến, và việc cache dùng chung một
  object mới thật sự an toàn.
- **Xóa dữ liệu thì phải có phanh.** Migration tự kiểm tra trước khi xóa cột, và đã thử bỏ phần kiểm tra để chắc là test bắt được.

## Câu hỏi còn mở

- `checkout` và `cancelOrder` vẫn không có transaction. Đây là rủi ro lớn nhất còn lại.
- 9 file test so sánh (khoảng 1.750 dòng) có ích khi học, nhưng trong một dự án thật thì nên nằm ngoài bộ test.
