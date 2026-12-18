# Learning — P10. State

> **Plan:** [../plans/20-P10-state.md](../plans/20-P10-state.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Hành vi phụ thuộc trạng thái được đặt vào object trạng thái.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** mỗi trạng thái là một object, tự biết việc nào được làm và sẽ chuyển sang trạng thái nào.
    - Mặc định là từ chối. Trạng thái nào cho phép việc gì thì tự ghi đè việc đó.
    - Người gọi không cần `if` theo trạng thái.
    - Khác Strategy: Strategy do bên ngoài chọn và đứng yên, State tự chuyển sang trạng thái kế tiếp.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một trạng thái mới, hoặc đổi luật của một trạng thái.
    - Luật của một trạng thái nằm trong một class, không rải ở từng lệnh.
    - Thêm một hành động mới thì vẫn phải xem lại các trạng thái.
- **Bẫy khi dùng quá đà:**
    - Ít trạng thái và ít hành vi: một `enum` là đủ.
    - Nhét việc phụ (hoàn tiền, gửi email) vào trạng thái, làm nó phải biết repository và cổng thanh toán.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`, có cả điểm thưởng và SMS. "Sau" không tính ba bước dọn đường.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR7 | 10 | 20 (7 file test) |
| Dòng đổi trong code cũ | +158 -42 | +105 -14 |
| Hàm có `if` theo trạng thái | 3 | 0 |
| Bug cũ: giao hai lần, hoàn tất đơn chưa giao | Sửa khi làm CR7 | Trạng thái tự từ chối |
| Thời gian làm CR7 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Mặc định là từ chối.** `CompletedState` và `CancelledState` không có dòng luật nào mà vẫn đúng. Quên cho phép thì báo lỗi ngay,
  còn quên cấm thì không ai biết.
- **Trạng thái trả lời, `OrderService` làm việc.** Nhờ vậy test cả bảng chuyển trạng thái mà không cần repository hay cổng thanh toán.
- **Thứ tự là một phần của thiết kế khi không có transaction.** Hoàn tiền, đổi trạng thái, rồi mới cộng kho. Có test cho trường hợp
  hỏng ở bước cộng kho.
- **Lớp bọc che mất khả năng của object bên trong.** `Retrying(Logging(FakePay))` không còn là `Refundable`, nên phải bọc riêng.
- **Tách khi có chỗ dùng thứ hai.** Hoàn tiền cần thử lại và đếm lần thử, nên `Retry` và `AttemptCounter` ra đời lúc này, không phải
  ở P5.
- **Decorator có giá của nó.** Thêm một hàm `increaseStock` phải sửa interface và 4 class cài đặt, kể cả bản giả.

## Câu hỏi còn mở

- 4 trạng thái và 3 bước chuyển có đáng 4 class không, hay một `enum` là đủ? F7 đã trả lời: `enum` là đủ, xem
  [ADR 06](../adr/06-F7-enum-cho-trang-thai-don-hang.md).
- `order.state().ship()` vẫn biên dịch được với đơn đã hủy, lúc chạy mới báo lỗi. Có bắt compiler chặn được không? (F7)
- Không có gì bắt người thêm việc vào `checkout` phải nhớ sửa `cancelOrder`.
- Chết giữa hoàn tiền và đổi trạng thái thì lần hủy sau vẫn gọi hoàn tiền lại. Chỉ an toàn nếu cổng kiểm tra trùng mã.
