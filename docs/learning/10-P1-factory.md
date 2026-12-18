# Learning — P1. Factory

> **Plan:** [../plans/10-P1-factory.md](../plans/10-P1-factory.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Gom việc chọn và tạo đúng class vào một chỗ.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** một chỗ duy nhất quyết định tạo class nào trong số các class cùng interface.
    - Database chỉ lưu chuỗi `"FREESHIP"`, code cần object `FreeShippingDiscount`. Factory làm việc đổi đó.
    - Người dùng chỉ biết interface `Discount`, không biết tên các class cụ thể.
    - Khác composition root (`Main`): `Main` ráp các service một lần lúc khởi động và biết trước cần class nào. Factory được gọi
      nhiều lần lúc chạy, và chọn class theo dữ liệu.
- **Nó làm loại thay đổi nào rẻ đi:** thêm, đổi tên hoặc bỏ một loại, chỉ sửa một chỗ.
    - Cũng là chỗ tự nhiên để từ chối loại không tồn tại, thay vì mỗi nơi tự xử lý một kiểu.
- **Bẫy khi dùng quá đà:**
    - Factory cho thứ chỉ có một class: thêm một lớp trung gian mà không có gì để chọn.
    - Nhánh `default` trả về một giá trị "cho qua": lỗi gõ sai biến mất trong im lặng.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| File biết chuỗi loại mã trong code chính | 1 (`Coupon`) | 1 (`DiscountFactory`) |
| File code phải chạm khi thêm loại mã thứ năm | 2: class mới và `Coupon` | 2: class mới và `DiscountFactory` |
| `coupon add TET FRESHIP ...` | `OK`, mã giảm 0 đồng | `ERROR INVALID_COUPON` |
| Mã loại lạ có sẵn trong database | Giảm 0 đồng | `INTERNAL_ERROR`, chi tiết trong log |

## Điều học được (sau khi refactor)

- **Số file phải chạm không giảm.** P1 chỉ đổi file nào phải chạm: từ `Coupon` sang một class có đúng một việc. Lợi ích lớn đã
  có từ S2.
- **Factory là nơi tốt để từ chối.** Mọi `Coupon` đều đi qua nó, nên chỉ cần một dòng là không ai tạo được mã loại lạ.
- **Báo lỗi sớm thay vì cho qua.** Gõ sai được phát hiện lúc admin tạo mã, không phải lúc khách hỏi sao không được giảm.
- **Factory khác composition root.** `Main` biết trước cần class nào, factory phải nhìn dữ liệu mới biết.

## Câu hỏi còn mở

- `Coupon` vẫn giữ cả `type`, `value`, `maxDiscount` lẫn `discount` suy ra từ chúng, vì phần lưu database cần ba giá trị đầu.
- Các loại `Discount` có nên là kiểu đóng (`sealed`) không? (F2)
