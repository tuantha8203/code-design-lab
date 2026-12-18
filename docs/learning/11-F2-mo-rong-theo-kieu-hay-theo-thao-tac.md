# Learning — F2. Mở rộng theo kiểu hay theo thao tác

> **Plan:** [../plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md](../plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Expression Problem. Class hierarchy làm rẻ việc thêm *kiểu* mới; sealed type kèm pattern matching làm rẻ việc thêm *thao tác* mới.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** code xử lý nhiều loại bằng nhiều thao tác giống một cái bảng. Hàng là loại, cột là thao tác.
    - OOP gom code theo hàng: mỗi loại một class, chứa mọi thao tác của nó.
    - FP gom code theo cột: mỗi loại chỉ là dữ liệu, mỗi thao tác là một hàm có `switch` trên các loại.
    - Expression Problem: cách gom nào cũng chỉ làm rẻ được một chiều.
    - `sealed`: danh sách loại là đóng, nên compiler biết `switch` có thiếu loại nào không.
- **Nó làm loại thay đổi nào rẻ đi:**
    - OOP: thêm **loại** mới là thêm một class. Thêm thao tác thì phải sửa mọi class.
    - FP: thêm **thao tác** mới là thêm một hàm. Thêm loại thì phải sửa mọi `switch`.
- **Bẫy khi dùng quá đà:**
    - Chọn theo sở thích cú pháp thay vì theo chiều hay thay đổi.
    - Viết `default` trong `switch` trên kiểu `sealed`: có loại mới thì compiler im lặng, lỗi lộ ra lúc chạy.
    - Cố làm rẻ cả hai chiều khi mới chỉ có một chiều thật sự thay đổi.

## Trước và sau

Code thật không đổi, nên bảng này so hai phương án trong `ExtensionStylesTest`. Số là số chỗ phải sửa trong code cũ.

| Việc | OOP | FP |
| --- | --- | --- |
| Thêm loại mã `PerItem` | 0 | 3 |
| Thêm thao tác `describe` | 5 | 0 |
| Làm thiếu thì compiler có nhắc không | Có | Có, trừ khi `switch` có `default` |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** OOP, giữ `interface Discount` như ở S2.
- **Câu hỏi quyết định lựa chọn:** loại hay thao tác, thứ nào hay được thêm hơn? Ở đây là loại mã.
- **ADR:** [`docs/adr/04-F2-giu-interface-cho-discount.md`](../adr/04-F2-giu-interface-cho-discount.md)

## Điều học được (sau khi refactor)

- **Không cách nào rẻ cả hai chiều.** Với OOP, giá của một thao tác mới tăng theo số loại. Với FP, giá của một loại mới tăng
  theo số thao tác.
- **Nhìn lịch sử thay đổi để chọn**, không nhìn cú pháp nào đẹp hơn.
- **"Không đổi gì" cũng là một kết quả.** So sánh xong mà giữ nguyên code thì ADR vẫn có ích: lần sau biết vì sao, và biết khi
  nào cần xem lại.
- **Không phải cứ nhiều loại là cần nhiều class.** `ErrorCode` (F4) có 13 loại lỗi nhưng không loại nào có hành vi riêng, nên
  một `enum` là đủ.

## Câu hỏi còn mở

- Áp hai mã cùng lúc (CR3) là thêm loại, thêm thao tác, hay là một chuyện khác hẳn? (P4)
