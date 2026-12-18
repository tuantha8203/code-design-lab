# Learning — F5. Hàm hay object

> **Plan:** [../plans/19-F5-ham-hay-object.md](../plans/19-F5-ham-hay-object.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Trong ngôn ngữ có lambda, nhiều pattern chỉ là một hàm. Higher-order function.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** hàm cũng là một giá trị, cất vào biến, truyền đi và trả về được.
    - Higher-order function là hàm nhận hoặc trả về hàm khác.
    - Nhiều pattern (Strategy, Decorator, Chain of Responsibility) có thể viết bằng một hàm thay vì một class.
    - Trong Java, interface có đúng một hàm thì nhận luôn lambda, nên hai cách dùng chung được.
- **Nó làm loại thay đổi nào rẻ đi:**
    - Hàm: thêm một biến thể nhỏ, không trạng thái; dùng lại một cách làm (như thử lại) cho nhiều việc khác kiểu.
    - Class: thêm cấu hình, trạng thái, hoặc thêm một hàm đi cùng các hàm cũ.
- **Bẫy khi dùng quá đà:**
    - Ép thứ có nhiều hàm thành nhiều `Map` lambda rời nhau: thêm loại mới mà quên một `Map` thì lỗi lúc chạy.
    - Lambda dài quá vài dòng: nó là một class không có tên.
    - Viết class cho mọi thứ: cả một file chỉ để bọc một dòng `if`.

## Trước và sau

Code thật không đổi. Số liệu dưới đây đo trong `FunctionOrObjectTest`.

| Chỉ số | Class | Hàm |
| --- | --- | --- |
| Quên luật `FREESHIP` khi thêm cách giao | Không biên dịch được | Lỗi lúc chạy |
| Số vòng lặp khi thử lại cho 2 kênh | 2 | 1 |
| Số dòng của luật "giỏ không rỗng" | 14 | 5 |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** giữ class ở cả ba chỗ. Tách hàm `retry` khi có kênh thứ hai cần thử lại.
- **Câu hỏi quyết định lựa chọn:** có nhiều hàm phải đi cùng nhau không, có trạng thái thay đổi không, có cần tên không? Cả ba
  đều không thì một hàm là đủ.
- **ADR:** [`docs/adr/05-F5-giu-class-tach-ham-khi-co-cho-dung-thu-hai.md`](../adr/05-F5-giu-class-tach-ham-khi-co-cho-dung-thu-hai.md)

## Điều học được (sau khi refactor)

- **Cấu hình không phải lý do để tạo class.** Hàm cũng nhớ được bảng phí. Trạng thái thay đổi mới là lý do.
- **Nhiều hàm phải đi cùng nhau thì interface canh giúp.** Tách thành nhiều `Map` thì phải tự nhớ.
- **Không nhất thiết phải chọn một.** Lớp bọc giữ interface, hàm bên trong giữ vòng lặp.
- **Chưa có chỗ dùng thứ hai thì chưa tách.** Tách sớm là đoán trước hình dạng của thứ chưa tồn tại.

## Câu hỏi còn mở

- Khi làm SMS và hoàn tiền, hàm `retry` có đủ dùng cho cả hai không?
