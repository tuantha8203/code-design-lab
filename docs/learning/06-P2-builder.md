# Learning — P2. Builder

> **Plan:** [../plans/06-P2-builder.md](../plans/06-P2-builder.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Dựng một object nhiều phần từng bước, với giá trị mặc định hợp lý.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** một object phụ giúp dựng object chính từng bước. Mọi field có sẵn giá trị mặc định, người gọi chỉ nêu
  những gì mình quan tâm. `build()` ở cuối gọi constructor thật, nên object dựng ra vẫn luôn hợp lệ.
- **Nó làm loại thay đổi nào rẻ đi:**
    - Thêm một field vào `Coupon` hoặc `Order`: thêm giá trị mặc định ở một builder, các test cũ không phải sửa.
    - Đọc và viết test: nhìn là thấy test đang nói về điều gì, `aCoupon().expiringOn(yesterday)`.
- **Bẫy khi dùng quá đà:**
    - Làm builder cho object nhỏ. `new Money(5000)` đã đủ rõ, thêm builder chỉ dài hơn.
    - Giá trị mặc định giấu mất điều quan trọng. Nếu kết quả của test phụ thuộc vào một giá trị, test phải nêu nó ra.
    - Quên một field bắt buộc thì compiler không báo, khác với constructor. Trong test, giá trị mặc định che được chuyện
      này; trong code chính thì đó là rủi ro thật.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số giá trị phải nêu để dựng "mã hết hạn hôm qua" | 6 | 1 |
| Số giá trị phải nêu để dựng "đơn của bob có dùng mã" | 10 (qua một hàm phụ) | 2 |
| Chỗ phải sửa trong test khi thêm một field vào `Coupon` | 1 hàm phụ và mọi lời gọi nó | 1 builder |
| Dòng code builder | 0 | 110 |
| Thời gian làm CR4 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Lợi ích là đọc dễ hơn, không phải code ngắn hơn.** Hai builder dài 110 dòng để phục vụ 13 test. Nó chỉ đáng khi còn
  nhiều test nữa sẽ dùng.
- **Test chỉ nêu thứ ảnh hưởng tới kết quả.** `aCoupon().percent(10).expiringOn(TODAY)`: kỳ vọng giảm 30.000 phụ thuộc vào
  10%, nên phải ghi 10% ra, dù đó cũng là giá trị mặc định.
- **Builder có thể vô tình che bug.** Nếu `OrderBuilder` tự chép list, test "sửa list gốc thì đơn không đổi" sẽ luôn xanh,
  kể cả khi `Order` quên `List.copyOf`. Vì vậy `withLines` cố ý không chép.
- **Phải thử phá mới biết test có bắt được lỗi không.** Bỏ `List.copyOf` thì test `linesCannotBeModified` vẫn xanh, vì list
  đưa vào là `List.of(...)`, vốn đã không sửa được. Đưa `ArrayList` vào thì test mới có tác dụng.

## Câu hỏi còn mở

- Code chính vẫn gọi constructor `Order` 10 tham số ở 4 chỗ. Cho `Order` giữ một `PriceBreakdown` thay cho 4 `Money` rời thì
  còn 7 tham số. Làm ở F3?
- Số builder nên dừng ở đâu? Hiện chỉ làm cho object có nhiều field và được dựng ở nhiều test.
