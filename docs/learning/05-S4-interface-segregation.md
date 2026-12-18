# Learning — S4. Interface Segregation

> **Plan:** [../plans/05-S4-interface-segregation.md](../plans/05-S4-interface-segregation.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Người dùng không nên phải phụ thuộc vào method họ không dùng. Interface nên hẹp, nhưng không vụn.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** chia interface theo **người dùng**, để không ai phải nhận method mình không gọi.
    - Chia interface không có nghĩa là chia class. Một class PostgreSQL vẫn cài đặt cả ba interface, mỗi người dùng nhìn
      nó qua một ô cửa vừa đủ.
    - Khác với SRP. SRP nhìn từ phía người viết: class này có bao nhiêu lý do để sửa? ISP nhìn từ phía người gọi: mình có
      bị ép nhận thứ thừa không?
- **Nó làm loại thay đổi nào rẻ đi:** thay đổi dành riêng cho một nhóm người dùng.
    - Thêm một báo cáo mới: chỉ đụng `ReportQueries`, không phải sửa class giả dùng để test tính giá và `checkout`.
    - Viết class giả: chỉ viết những method được dùng.
    - Đọc code: nhìn constructor là biết service cần gì. `PricingService` nhận `CouponUsage` thì rõ là nó chỉ đếm lượt.
- **Bẫy khi dùng quá đà:**
    - Mỗi method một interface. Constructor phải nhận cả chục tham số, và phải mở nhiều file mới hiểu một việc.
    - Tách khi chưa thấy đau. `CartRepository` có 5 method, `OrderService` chỉ dùng 2, nhưng chưa ai phải viết method thừa
      vì chuyện đó, nên để yên.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số method `PricingService` phải nhận về đơn hàng | 10 (dùng 2) | 2 (dùng 2) |
| Số method `OrderService` phải nhận về đơn hàng | 10 (dùng 4) | 4 (dùng 4) |
| Số method `ReportService` phải nhận về đơn hàng | 10 (dùng 4) | 4 (dùng 4) |
| Method giả chỉ để ném `UnsupportedOperationException` | 3 | 0 |
| Dòng class giả | 197 | 180 |
| Số interface trong `repository/` | 4 | 6 |
| Class giả phải sửa khi thêm một báo cáo mới | 1 | 0 |
| Thời gian làm CR4 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Chia interface không phải chia class.** `JdbcOrderRepository` vẫn là một class, không câu SQL nào đổi. `Main` truyền
  cùng một object vào ba chỗ, mỗi chỗ nhìn nó bằng một kiểu khác nhau.
- **Dấu hiệu dễ thấy nhất là method viết chỉ để cho đủ.** Ba method ném `UnsupportedOperationException` cho biết interface
  đang quá rộng với người dùng đó.
- **Tên interface nói lên người dùng cần gì.** `PricingService(CouponRepository, CouponUsage, Clock)` đọc là hiểu: tìm mã,
  đếm lượt, xem ngày.
- **Lợi ích ở đây nhỏ, vì project nhỏ.** Class giả chỉ ngắn đi 17 dòng. Phần đáng giá hơn là báo cáo và tính giá không còn
  ảnh hưởng lẫn nhau.
- **Đo trước khi tách.** Đếm xem ai gọi method nào mới thấy ba nhóm không trùng nhau. Với `CartRepository` thì chưa thấy đau,
  nên để yên.

## Câu hỏi còn mở

- `ReportQueries` vẫn trả `long[]` và `String[]`, phải đọc comment mới biết phần tử nào là gì. Đổi thành `record` ở F6?
- CR7 thêm hoàn tiền, mà QuickPay không hỗ trợ. Tách interface cho `refund` (ISP), hay để cổng đó báo lỗi (S3, LSP)?
