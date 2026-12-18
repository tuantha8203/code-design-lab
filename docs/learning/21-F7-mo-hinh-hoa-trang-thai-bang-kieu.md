# Learning — F7. Mô hình hóa trạng thái bằng kiểu

> **Plan:** [../plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md](../plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

"make illegal states unrepresentable": để compiler chặn trạng thái sai thay vì kiểm tra lúc chạy.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** làm cho điều sai không viết ra được, thay vì kiểm tra lúc chạy.
    - Mỗi trạng thái là một kiểu riêng. Hàm chỉ nhận đúng kiểu nó cần, nên gọi sai thì không biên dịch được.
    - Mỗi kiểu mang dữ liệu riêng của nó, ví dụ chỉ đơn đã hủy mới có ngày hủy.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một trạng thái, hoặc thêm dữ liệu cho một trạng thái.
    - Với `sealed` và `switch` không có `default`, compiler chỉ ra mọi chỗ chưa xử lý trạng thái mới.
    - Không phải viết test cho những bước chuyển không thể viết ra được.
- **Bẫy khi dùng quá đà:**
    - Các trạng thái không có dữ liệu riêng thì phải chép lại cùng các field cho từng kiểu.
    - Tưởng là không cần kiểm tra lúc chạy nữa: dữ liệu từ database hay từ người dùng vẫn phải kiểm tra một lần ở cửa vào.
    - Viết `default` trong `switch`, làm compiler im lặng khi có trạng thái mới.

## Trước và sau

| Chỉ số | Trước (State pattern, P10) | Sau (`enum`) |
| --- | --- | --- |
| Số file cho trạng thái đơn | 6 | 1 |
| Số dòng | 97 | 26 |
| Chỗ phải sửa khi thêm trạng thái "Đang hoàn tiền" | 4 | 3 |
| Quên luật của trạng thái mới | Biên dịch được | Không biên dịch được |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** `enum` cùng một bảng chuyển, nằm giữa hai phương án.
- **Câu hỏi quyết định lựa chọn:** mỗi trạng thái có dữ liệu riêng hay cách xử lý riêng không? Không có thì một cái bảng là đủ.
- **ADR:** [`docs/adr/06-F7-enum-cho-trang-thai-don-hang.md`](../adr/06-F7-enum-cho-trang-thai-don-hang.md)

## Điều học được (sau khi refactor)

- **Dùng pattern rồi bỏ đi cũng là một kết quả.** State pattern ở P10 không sai, chỉ là lớn hơn bài toán. Có test đầu-cuối nên bỏ đi
  rất rẻ.
- **"Mặc định là từ chối" có mặt trái.** Nó an toàn, nhưng làm compiler im lặng khi quên luật của trạng thái mới.
- **Compiler chỉ bảo vệ được phần code sau cửa vào.** Dữ liệu từ database luôn phải kiểm tra lúc chạy ít nhất một lần.
- **Muốn biết compiler có bắt được không thì thử biên dịch thật.** Thử năm chỗ sai thì hai chỗ vẫn lọt.

## Câu hỏi còn mở

- Có nên thêm `REFUNDING` vào code thật không? Nó để lại dấu vết khi chương trình chết giữa lúc hoàn tiền, nhưng cần thêm một lệnh để
  xử lý các đơn bị kẹt.
