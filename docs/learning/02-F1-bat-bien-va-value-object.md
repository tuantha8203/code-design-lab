# Learning — F1. Bất biến và value object

> **Plan:** [../plans/02-F1-bat-bien-va-value-object.md](../plans/02-F1-bat-bien-va-value-object.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Encapsulation (OOP) và immutability (FP) cùng bảo vệ một thứ: trạng thái luôn hợp lệ. Aliasing. Tell, Don't Ask.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** cách làm cho dữ liệu sai không tồn tại được.
    - Value object là một kiểu nhỏ thay cho `long` / `int` / `String` trần (`Money`, `Quantity`, `CouponCode`). Nó tự
      kiểm tra lúc được tạo, và so sánh bằng giá trị chứ không bằng id.
    - Để không ai sửa bậy `Order`, có hai cách. Encapsulation (OOP): vẫn sửa được, nhưng chỉ qua method có kiểm tra.
      Immutability (FP): không sửa được, muốn khác thì tạo object mới. Cả hai cùng bảo vệ một thứ: trạng thái luôn hợp
      lệ.
    - Aliasing: Java chỉ giữ con trỏ tới object. Hai nơi cùng giữ con trỏ tới một `List` thì nơi này sửa, nơi kia đổi
      theo. `final` không chặn được, phải sao chép list.
- **Nó làm loại thay đổi nào rẻ đi:**
    - Thêm hoặc đổi luật của một giá trị (tiền không âm, số lượng phải lớn hơn 0): sửa một chỗ trong kiểu đó, không phải
      thêm `if` ở từng service.
    - Tìm bug "ai đã sửa đơn này": chỉ cần nhìn trong `Order`, không phải tìm khắp code.
    - Đổi kiểu của một tham số: truyền nhầm loại thì compiler báo ngay, không đợi tới lúc chạy.
- **Bẫy khi dùng quá đà:**
    - Bọc mọi thứ thành kiểu riêng thì thừa code, lại phải đổi qua lại với `long` khi đọc/ghi database. Chỉ bọc giá trị
      có luật riêng hoặc dễ nhầm.
    - Tưởng `record` là bất biến hoàn toàn. `record` chỉ khóa field, `List` bên trong vẫn sửa được nếu không dùng
      `List.copyOf`. `List.copyOf` cũng không sao chép từng phần tử, nên `OrderLine` cũng phải bất biến.
    - Kiểu riêng không bắt được mọi lỗi nhầm: đổi chỗ `subtotal` với `discount` vẫn compile, vì cả hai cùng là `Money`.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Setter public trong `model/` | 27 (riêng `Order`: 9) | 4, đều ở `Product` (riêng `Order`: 0) |
| Số dòng trong `model/` | 324 (5 file) | 216 (9 file, thêm 4 kiểu mới) |
| `cart add` số lượng 0 hoặc âm | `OK` | `ERROR INVALID_QUANTITY` |
| `product add` giá âm | `OK` | `ERROR INVALID_PRICE` |
| `coupon add` có số âm hoặc giảm quá 100% | `OK` | `ERROR INVALID_COUPON` |
| Test không cần database | 0 | 31 |
| Tổng số test | 32 | 67 |
| File golden master | — | không đổi |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** FP. `Order` là `record`, constructor dùng `List.copyOf`, gán id bằng `withId`.
- **Câu hỏi quyết định lựa chọn:** hỏi hai câu theo thứ tự.
    1. Giá trị đổi thì nó còn là cùng một thứ không? Không còn thì là value object, luôn bất biến (`Money`). Vẫn còn thì
       là entity (`Order`), hỏi tiếp câu 2.
    2. Nó được dùng thế nào? Sửa nhiều lần và nhiều nơi cần thấy ngay thì OOP. Đọc lên, dùng rồi bỏ thì FP cũng được.
       `Order` thuộc loại sau.
- **ADR:** [`docs/adr/01-F1-order-bat-bien.md`](../adr/01-F1-order-bat-bien.md)

## Điều học được (sau khi refactor)

- **Luật nằm trong constructor thì không ai lách được.** `Money.minus` không cần `if`: kết quả âm thì constructor tự ném
  lỗi. Nhưng chỉ cần còn một setter là lách được, nên `Coupon` phải bỏ setter cùng lúc với việc thêm kiểm tra.
- **Thứ chữa bug aliasing là việc chép list, không phải chữ `class` hay `record`.** `LeakyRecord` trong
  `OrderAliasingTest` là `record` mà vẫn hở.
- **Entity vẫn viết được bằng FP.** Danh tính nằm ở `id`, không nằm ở con trỏ. Hai object cùng `id` là hai ảnh chụp của
  một đơn ở hai thời điểm. Đơn thật là dòng trong database.
- **Không phải số nào cũng nên bọc.** `stock` và `findQuantity` vẫn là `int`, vì ở đó 0 là giá trị hợp lệ.
- **Value object không biết mã lỗi.** `Money` chỉ nói "không được âm"; controller mới dịch thành `INVALID_PRICE`.
- **Cái giá có thật:** phải mở ra và bọc lại ở mọi chỗ đọc/ghi database, và `CouponCode` không tự chữa được `null`.

## Câu hỏi còn mở

- Đơn không dùng mã vẫn là `null`. Dùng `Optional`, hay một kiểu riêng cho "không có mã"?
- `total` vẫn truyền từ ngoài vào `Order`, nên vẫn tạo được đơn có tổng không khớp. Có nên để `Order` tự tính như
  `PriceBreakdown`?
- Id `0` nghĩa là "chưa lưu". F7 (mỗi trạng thái một kiểu) có bỏ hẳn được nó không?
- `Coupon.value` lúc là phần trăm, lúc là tiền. Tách ở S2 hay F2?
