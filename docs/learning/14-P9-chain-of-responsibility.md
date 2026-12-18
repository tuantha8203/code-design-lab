# Learning — P9. Chain of Responsibility

> **Plan:** [../plans/14-P9-chain-of-responsibility.md](../plans/14-P9-chain-of-responsibility.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Yêu cầu đi qua một chuỗi handler; mỗi handler cho qua, chặn lại, hoặc xử lý.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** mỗi bước kiểm tra là một object, xếp thành một chuỗi có thứ tự. Yêu cầu đi lần lượt qua chuỗi và dừng ở bước
  đầu tiên chặn nó.
    - `checkout` chỉ biết có một chuỗi, không biết trong đó có những luật nào.
    - Thứ tự nằm ở một danh sách, đọc một lần là thấy hết.
    - Khác Specification (P8): ở đó cần mọi lý do và ghép tự do, ở đây cần thứ tự và dừng sớm.
- **Nó làm loại thay đổi nào rẻ đi:** thêm, bỏ hoặc đổi thứ tự một bước kiểm tra mà không sửa `checkout`.
    - Mỗi luật tự giữ nguồn dữ liệu nó cần (cờ bảo trì, bảng khách, số đơn cũ), nên `OrderService` không phình ra theo.
- **Bẫy khi dùng quá đà:**
    - Chuỗi chỉ có hai bước cố định: `if` là đủ.
    - Gộp vào một chuỗi những luật cần dữ liệu ở các thời điểm khác nhau, rồi phải truyền dữ liệu còn rỗng.
    - Quên test thứ tự: đổi chỗ hai dòng trong danh sách là đổi lỗi khách thấy, và compiler không nhắc.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR11 | 10 | 21 (9 file code mới) |
| Dòng thêm vào `OrderService` | 49 | 0 |
| Dòng đổi trong code cũ | +157 -1 | +90 -9 |
| Nơi đọc được thứ tự các luật | 3 chỗ trong `checkout` | 1 danh sách trong `Main` |
| Bug sinh ra khi làm CR11 | 0 | 0 |
| Thời gian làm CR11 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Thêm bốn luật mà `OrderService` không đổi dòng nào.** Đây là thứ pattern này mua được.
- **Pattern không làm CR nhỏ đi.** Bảng, truy vấn và lệnh mới vẫn phải viết, và số file tăng gấp đôi.
- **Một danh sách cần mọi phần tử nhận cùng một kiểu.** Bản thô không gom được luật vì mỗi hàm một chữ ký.
  `CheckoutRequest` gom dữ liệu lại, nên duyệt được bằng vòng lặp.
- **Dữ liệu có sẵn lúc nào quyết định có mấy chuỗi.** Luật đơn đầu tiên cần tổng tiền, nên nằm ở chuỗi thứ hai với kiểu
  `PricedCheckout`. Xếp nhầm chuỗi thì không biên dịch được.
- **Thứ tự cần test riêng.** Đổi chỗ hai dòng trong `Main` vẫn biên dịch bình thường. Thử đổi ba cặp luật cạnh nhau, test bắt
  được cả ba.
- **Cùng câu hỏi với P8, câu trả lời khác.** Bốn luật áp mã ít đổi và dùng chung một nguồn dữ liệu nên giữ `if`. Các luật ở đây
  mỗi cái một nguồn dữ liệu, và có yêu cầu thật đòi chen vào giữa.

## Câu hỏi còn mở

- Luật mã giảm giá vẫn nằm giữa hai chuỗi, nên danh sách trong `Main` chưa phải là toàn bộ thứ tự.
- `QuantityLimitRule`, `InStockRule` và chính `checkout` đều đọc lại từng sản phẩm. Thêm cache ở đâu thì hợp? (P5)
- Constructor của `OrderService` giờ có 8 tham số. Có phải dấu hiệu nó đang làm quá nhiều việc không? (P6)
