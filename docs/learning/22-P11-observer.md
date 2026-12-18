# Learning — P11. Observer

> **Plan:** [../plans/22-P11-observer.md](../plans/22-P11-observer.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Bên phát sự kiện không cần biết ai đang nghe.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** bên phát chỉ thông báo chuyện vừa xảy ra, ai quan tâm thì tự nghe.
    - Bên phát không biết có bao nhiêu người nghe và họ làm gì.
    - Danh sách người nghe và thứ tự của họ nằm ở `Main`.
    - Một người nghe bị lỗi không làm hỏng bên phát và không chặn người khác.
- **Nó làm loại thay đổi nào rẻ đi:** thêm hoặc bỏ một việc phụ xảy ra sau một sự kiện.
    - Thêm một class và một phần tử trong danh sách, không sửa `checkout`.
    - Test `checkout` không cần biết tới email hay SMS.
- **Bẫy khi dùng quá đà:**
    - Đưa việc bắt buộc (trừ kho, lưu đơn) thành người nghe: nó hỏng mà đơn vẫn báo thành công.
    - Đọc bên phát không thấy chuyện gì xảy ra tiếp theo, phải đi tìm danh sách người nghe.
    - Người nghe âm thầm phụ thuộc vào thứ tự của nhau.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`. "Sau" làm nhiều hơn: cả trừ điểm, SMS khi hủy, log và thử lại SMS.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR6 | 9 | 15 (2 file test) |
| Dòng đổi trong `OrderService` | +20 -6 | 0 |
| Chỗ phải chạm khi thêm kênh thứ tư | 6 | 2 |
| Bug sinh ra khi làm CR6 | 0 | 1, test bắt được |
| Thời gian làm CR6 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Câu hỏi để chọn:** việc này hỏng mà đơn vẫn báo `OK` thì có chấp nhận được không? Được thì làm người nghe, không được thì để lại
  trong `checkout`.
- **`sealed` cộng `switch` không có `default` nhắc việc hộ.** Đã thử: xóa dòng trừ điểm khi hủy thì không biên dịch được. Nó chỉ nhắc
  với việc phụ; việc thêm thẳng vào `checkout` thì vẫn phải tự nhớ.
- **Sự kiện phải kể đúng chuyện vừa xảy ra.** Phát đi đơn cũ thì người nghe thấy "đã hủy" mà đơn vẫn `PAID`.
- **Sự kiện thay cho danh sách tham số.** `Notifier` từ hai hàm ba tham số còn một hàm `send(event)`, nên mỗi lớp bọc cũng chỉ còn một hàm.
- **Tách đúng lúc.** Hàm `Retry` tổng quát hóa khi có kiểu kết quả thứ hai, đúng như ADR 05 đã hẹn.

## Câu hỏi còn mở

- Người nghe bị lỗi thì chỉ có một dòng log, không tự chạy lại. Muốn chắc chắn thì phải lưu sự kiện vào database (outbox).
- Hủy một đơn có từ trước khi có điểm thưởng thì khách bị trừ điểm chưa từng được cộng, có thể xuống âm. Muốn đúng thì đơn phải
  nhớ số điểm đã cộng.
- `ShopController` đã có 12 tham số. (P6)
