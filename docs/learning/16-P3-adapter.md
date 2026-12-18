# Learning — P3. Adapter

> **Plan:** [../plans/16-P3-adapter.md](../plans/16-P3-adapter.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Dịch interface của bên thứ ba sang interface do mình định nghĩa.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** một class dịch interface của bên thứ ba sang interface do mình định nghĩa.
    - Giống cục chuyển đổi ổ cắm: ổ cắm là của mình, mỗi loại phích có một cục chuyển riêng.
    - Interface viết theo thứ mình cần, không bắt chước cách bên kia làm.
    - Khác Strategy (P7): Strategy tự chứa luật, Adapter chỉ dịch.
- **Nó làm loại thay đổi nào rẻ đi:** thêm, đổi hoặc bỏ một thư viện bên ngoài.
    - Thư viện đổi API thì chỉ sửa adapter của nó.
    - Phần còn lại test được mà không cần thư viện thật.
- **Bẫy khi dùng quá đà:**
    - Bọc adapter cho code của chính mình: sửa thẳng code đó cho khớp interface là xong.
    - Để "ngôn ngữ" của bên kia (callback, mã số) lọt vào interface của mình.
    - Nhét luật nghiệp vụ vào adapter: cổng nào cũng phải chép lại, và rất dễ quên.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`. Không tính 2 file SDK của QuickPay.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR5 | 4 | 8 (3 file test) |
| Dòng đổi trong code cũ | +49 -1 | +26 -3 |
| Chỗ phải chạm khi thêm cổng thứ ba | 4 | 1 class mới và 1 dòng trong `Main` |
| Bug sinh ra khi làm CR5 | 0 | 0 |
| Thời gian làm CR5 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Interface viết theo thứ mình cần.** `charge` trả về `boolean`. Callback và mã 0, 51 chỉ có trong `QuickPayAdapter`.
- **Adapter chỉ dịch, không quyết định.** Luật đơn 0đ nằm ở `PaymentService`, nên cổng nào cũng được hưởng.
- **Code của mình thì không cần adapter.** `FakePayGateway` cài thẳng interface.
- **Đã làm việc gần giống từ S5.** `JdbcOrderRepository` cũng dịch từ interface của mình sang một thứ bên ngoài.
- **Im lặng không phải là thành công.** Hộp chứa kết quả bắt đầu bằng -1. Nếu bắt đầu bằng 0 như bản thô thì khi QuickPay không
  gọi lại, đơn vẫn được coi là đã trả tiền.

## Câu hỏi còn mở

- Hợp đồng của `PaymentGateway` mới là comment ("amount luôn lớn hơn 0"). Làm sao chắc chắn mọi cổng đều giữ đúng? (S3)
- QuickPay ném exception thì khách thấy `INTERNAL_ERROR`. Có nên đổi thành `PAYMENT_FAILED` không?
- `paymentRef` không gắn với đơn. (P10)
