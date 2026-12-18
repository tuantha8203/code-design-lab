# Learning — S2. Open/Closed

> **Plan:** [../plans/09-S2-open-closed.md](../plans/09-S2-open-closed.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Thêm hành vi mới bằng cách thêm code, không sửa code cũ. Chỉ "mở" được theo một chiều thay đổi.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** thêm hành vi mới bằng cách thêm code mới, không sửa code đang chạy đúng.
    - Tìm phần hay đổi (cách giảm giá của từng loại mã), đặt nó sau một interface. Phần ổn định (`PriceCalculator`) chỉ gọi
      interface, không biết đang gọi loại nào.
    - Vẫn còn một chỗ phải sửa: nơi đổi chuỗi `"FREESHIP"` thành object. Mục tiêu là chỗ đó chỉ có một, và chỉ thêm một dòng.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một **loại** mới của thứ đã có.
    - Viết loại mới trong file riêng, không có nguy cơ làm hỏng các loại cũ.
    - Mọi điều về một loại mã (cách tính, giá trị hợp lệ) nằm trong một class.
- **Bẫy khi dùng quá đà:**
    - Chỉ "mở" được theo một chiều. Thêm loại mã thì rẻ, nhưng thêm một **thao tác** cho mọi loại (ví dụ in mô tả) thì phải
      sửa tất cả các class.
    - Dựng sẵn interface cho thứ mới có một loại. Đoán sai chiều thay đổi thì vừa thừa code vừa phải sửa lại.
    - Interface quá hẹp: `apply(...) → Money` đủ cho `PERCENT` và `FIXED`, nhưng `FREESHIP` cần đổi phí ship.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Dòng code thêm cho CR1 | 28 | 30 |
| Trong đó, dòng chèn vào code cũ | 28 | 2 |
| Số chỗ phải sửa trong code cũ | 6 | 1 |
| File code phải chạm khi thêm một loại mã | 2 | 2: class mới và `Coupon` |
| `PriceCalculator` phải sửa khi làm CR1 | — | 0 dòng |
| Bug sinh ra khi làm CR1 | 1 | 0 |
| Thời gian làm CR1 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Open/Closed không làm code ít đi.** Số dòng gần như bằng nhau, số file còn tăng. Cái được là gần như không phải chạm vào
  code đang chạy đúng.
- **Chọn interface theo loại khó nhất, không theo loại dễ nhất.** `PERCENT` và `FIXED` chỉ cần tạm tính. `BUY2GET1` cần từng
  dòng hàng, `FREESHIP` cần đổi phí ship. Interface phải vừa với cả bốn.
- **Chỉ đưa ra sau interface phần khác nhau.** Hạn dùng, đơn tối thiểu, số lượt giống nhau cho mọi loại nên ở lại một chỗ.
- **Các plan trước dọn đường cho plan này.** S1 gom hai bản thành một; F3 làm cho `lines` có sẵn trong tay lõi. Không có chúng
  thì S2 phải làm ở hai nơi.

Plan này làm rẻ loại thay đổi nào? **Thêm một loại mã giảm giá mới**, đo ở CR1.

## Câu hỏi còn mở

- Quên đăng ký loại mới trong `switch`, hoặc admin gõ sai tên loại, thì mã vẫn lưu được và giảm 0 đồng. Có nên từ chối? (P1)
- `report discounts` ghi `FREESHIP` giảm 0 đồng, nên admin không biết shop đã miễn bao nhiêu tiền ship.
- Nếu mỗi loại mã cần thêm một dòng mô tả cho khách thì phải sửa cả bốn class. Có cách nào khác không? (F2)
