# Learning — P6. Facade

> **Plan:** [../plans/23-P6-facade.md](../plans/23-P6-facade.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Một cửa vào đơn giản che một nhóm thành phần phức tạp.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Vấn đề:** một lần đặt hàng phải làm nhiều bước đúng thứ tự. Giao diện thứ hai mà tự viết lại các bước đó thì có hai bản, sửa bản
  này quên bản kia là hai nhóm khách mua hàng theo hai luật khác nhau.
- **Nó là gì:** một cửa vào đơn giản che một nhóm thành phần phức tạp. Bên gọi chỉ biết `checkout(khách, mã)`, không biết bên trong có
  bao nhiêu bước. Trong repo này `OrderService` đã là Facade; tôi dùng nó từ đầu mà không gọi tên.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một giao diện mới, và đổi các bước bên trong mà không phải sửa giao diện nào.
- **Nó không giải quyết gì:** phần "keo" của từng giao diện (đọc tham số, in kết quả, đổi lỗi). Phần đó mỏng đi nhờ kiểu dữ liệu rõ
  ràng: `PriceBreakdown`, `ErrorCode`, `Quantity`.
- **Bẫy khi dùng quá đà:** gom mọi thứ vào một Facade thì thành God class; tạo Facade chỉ để chuyển tiếp thì thừa một lớp.

**Facade khác Adapter ở đâu?** Cả hai đều đứng trước thứ khác và che nó đi, nhưng khác mục đích. Adapter **đổi hình dạng**: interface
`PaymentGateway` có trước, `QuickPayAdapter` ép SDK cho khớp với nó, thường chỉ bọc một thứ. Facade **làm cho dễ dùng**: không phải khớp
với interface nào, nó tự đặt ra một hàm đơn giản cho cả nhóm thành phần.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR12 | 5 | 5 (2 file test) |
| File code cũ phải sửa | 2 | 1 (`Main`) |
| Dòng đổi trong `OrderService` | 0 | 0 |
| Bug sinh ra khi làm CR12 | 0 | 0 |
| Thời gian làm CR12 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Pattern có thể đã nằm sẵn trong code.** Plan bảo tạo `CheckoutService`, nhưng `OrderService` đã làm việc đó. Nhận ra và gọi đúng tên
  là đủ, không cần thêm class.
- **Số liệu gần như không đổi so với bản thô,** vì bản thô cũng đã có Facade. Thứ tốt lên là phần keo: không còn `long[]`, không còn đoán
  lỗi theo chuỗi. Đó là công của các plan trước, không phải của Facade.
- **Facade không lo chuyện chạy cùng lúc.** Một cửa vào mà hai luồng cùng bước qua thì vẫn sai: bỏ khóa đi, 8 khách cùng mua được một
  món hàng cuối cùng.
- **`switch` không có `default` làm việc hai lần:** ở sự kiện (P11) và ở bảng status. Thêm một `ErrorCode` là compiler chỉ ra chỗ quên.

## Câu hỏi còn mở

- Khóa chung chỉ đúng khi chạy một tiến trình. Hai tiến trình cùng một database vẫn bán trùng được; cách đúng là transaction và trừ kho
  có điều kiện ở database.
- `CartService.showCart` và `OrderService.checkout` vẫn cùng viết đoạn đổi giỏ hàng thành `OrderLine`. (Đã gộp vào `CartLines` ở CR14.)
- `ShopController` vẫn có 12 tham số. Facade không phải thuốc cho việc này; plan P13 (Command) mới nhắm vào nó.
