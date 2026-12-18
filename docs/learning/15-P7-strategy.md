# Learning — P7. Strategy

> **Plan:** [../plans/15-P7-strategy.md](../plans/15-P7-strategy.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Một họ thuật toán thay thế được cho nhau, chọn lúc chạy.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** nhiều cách làm cùng một việc, mỗi cách một object, cùng interface. Chọn một cái lúc chạy rồi dùng.
    - `if` theo tên chỉ xảy ra một lần, lúc chọn. Sau đó chỉ gọi hàm của object đã chọn.
    - Cấu trúc giống `Discount` ở S2. Khác ở ý định: ở đó loại mã đến từ dữ liệu, ở đây khách chọn cách tính.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một cách tính mới.
    - Mọi luật của một cách giao (phí, và `FREESHIP` làm gì với nó) nằm trong một class.
    - `fee` nhận cả các dòng hàng, nên cách mới tự lấy thứ nó cần từ đó mà không đổi chữ ký hàm.
- **Bẫy khi dùng quá đà:**
    - Chỉ có một cách tính: một hằng số hoặc một hàm là đủ.
    - Chuỗi `if` quay lại ở chỗ khác, ví dụ mã `FREESHIP` tự hỏi "đang là `EXPRESS` hay `PICKUP`?". Phải hỏi chính object đã
      chọn.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR10 | 11 | 18 (6 file test) |
| Dòng đổi trong code cũ | +85 -16 | +75 -16 |
| Hàm có `if` theo tên cách giao | 3 | 0 |
| Chỗ phải chạm khi thêm một cách giao không cần dữ liệu mới | 3 hàm | 1 class mới và 1 phần tử trong `ShippingMethods` |
| Tham số của `Order` | 11 | 8 |
| Bug sinh ra khi làm CR10 | 1 | 0 |
| Thời gian làm CR10 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Hỏi object, đừng hỏi tên của nó.** `FreeShippingDiscount` gọi `shippingMethod.feeWithFreeShip(...)`, nên `EXPRESS` và
  `PICKUP` tự trả lời. Nếu nó tự `if` theo tên thì chuỗi `if` chỉ chuyển nhà.
- **Strategy và S2 cùng một cấu trúc.** Tên pattern nói ý định: ở đây là một cách tính được chọn cho mỗi giỏ.
- **Strategy chỉ làm rẻ phần tính.** Lưu lựa chọn, lưu vào đơn, lệnh mới vẫn phải viết, và đó là phần lớn của CR10.
- **Gom tham số trước khi thêm tham số.** `Order` từ 10 còn 7 rồi mới lên 8. `PricingInput` gom dòng hàng và cách giao, nên lần
  sau thêm dữ liệu thì chữ ký của `Discount.apply` không đổi.
- **Đơn hàng ghi lại quyết định, không chỉ kết quả.** Phí 0đ không nói được khách tới lấy hay được miễn phí ship.
- **Đổi tên khi việc làm thay đổi.** `deleteByCustomer` thành `clear`, vì nó xóa thêm cách giao.

## Câu hỏi còn mở

- Cách giao theo cân nặng cần thêm cân nặng vào `OrderLine`. Có nên để `OrderLine` biết cân nặng không?
- `status` của `Order` vẫn là chuỗi. (P10)
- Chưa lệnh nào cho xem cách giao của một đơn. (CR9)
