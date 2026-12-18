# Learning — F4. Exception hay Result

> **Plan:** [../plans/08-F4-exception-hay-result.md](../plans/08-F4-exception-hay-result.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Lỗi nghiệp vụ dự kiến được và lỗi hạ tầng; exception và `Result`/`Either`.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** hai cách báo lỗi, hợp với hai loại lỗi khác nhau.
    - Lỗi nghiệp vụ: lường trước được, xảy ra hằng ngày (mã hết hạn, hết hàng). Người gọi cần phản ứng.
    - Lỗi hạ tầng: không lường trước được (mất kết nối database). Không ai ở giữa xử lý được, chỉ ghi log và báo "hệ thống
      lỗi".
    - Exception: lỗi tự bay lên qua các lớp cho tới khi có người bắt. Compiler không nhắc ai phải bắt.
    - `Result`: lỗi là một giá trị trả về. Phải mở ra mới lấy được kết quả, nên không quên được, nhưng mỗi lớp ở giữa phải
      tự chuyển tiếp.
- **Nó làm loại thay đổi nào rẻ đi:**
    - Thêm một lỗi nghiệp vụ mới: có kiểu riêng thì tìm được mọi chỗ dùng nó, gõ sai là không biên dịch được.
    - Đổi cách báo lỗi cho khách: sửa ở một chỗ, không lẫn với lỗi database.
- **Bẫy khi dùng quá đà:**
    - Dùng `Result` cho mọi thứ, kể cả lỗi database: lớp nào cũng phải chuyển tiếp một lỗi mà không ai xử lý được.
    - Một class exception cho mỗi lỗi, trong khi mọi lỗi đều được xử lý y như nhau: nhiều file mà không được gì.
    - Bắt `RuntimeException` quá rộng: che luôn cả bug trong code.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Chỗ bắt lỗi để in `ERROR <mã>` trong controller | 5 khối `catch (RuntimeException)` | 1 chỗ, ở `handle` |
| Mã lỗi gõ sai có biên dịch được không | Có | Không |
| Method trả `null` khi không tìm thấy | 3 | 0 |
| Khách thấy gì khi database lỗi | `ERROR org.postgresql...` | `ERROR INTERNAL_ERROR` |
| Giỏ hàng tràn số tiền | `ERROR Tiền không được âm...` | `ERROR INTERNAL_ERROR` |
| Lệnh sai tham số (`order show abc`) | CLI dừng | `ERROR INTERNAL_ERROR` |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** exception, một class `ShopException` mang `ErrorCode`.
- **Câu hỏi quyết định lựa chọn:** người gọi có phản ứng khác nhau theo từng lỗi không? Ở đây không, mọi lỗi đều in ra như nhau.
- **ADR:** [`docs/adr/03-F4-loi-nghiep-vu-dung-exception.md`](../adr/03-F4-loi-nghiep-vu-dung-exception.md)

## Điều học được (sau khi refactor)

- **Có ba loại lỗi, không phải hai:** nghiệp vụ, hạ tầng, lập trình. Mỗi loại một kiểu thì mới xử lý khác nhau được.
- **`Result` cũng có kẽ hở.** Bỏ qua giá trị trả về thì lỗi biến mất trong im lặng.
- **`Optional` buộc người gọi trả lời câu "không có thì sao?"**, còn `null` thì không.
- **Thu hẹp `catch` làm lộ ra lỗi trước đây bị che.** Ca tràn số không có trong golden, nên test xanh vẫn chưa đủ: phải tự hỏi
  "cái `catch` cũ còn đang bắt những gì nữa".
- **Bắt rộng không xấu, nuốt lỗi mới xấu.** Một `catch (RuntimeException)` ở rìa, có ghi log, là lưới an toàn. Năm cái rải rác,
  in thẳng `getMessage()` cho khách, là che bug.

## Câu hỏi còn mở

- Lệnh thiếu hoặc sai tham số nên có mã lỗi riêng thay cho `INTERNAL_ERROR` không?
