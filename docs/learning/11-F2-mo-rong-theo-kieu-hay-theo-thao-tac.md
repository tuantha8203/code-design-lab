# F2. Mở rộng theo kiểu hay theo thao tác

> **Plan:** [11-F2-mo-rong-theo-kieu-hay-theo-thao-tac](../plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** trước khi chọn cách tổ chức code, hỏi "tôi sẽ thêm **loại** mới hay thêm **việc** mới nhiều hơn?".

## 1. Vấn đề

Đã có bốn loại mã giảm giá, mỗi loại một class có hàm `apply`. Hai yêu cầu có thể tới:

- **(a)** Thêm loại mã "giảm 5.000đ mỗi sản phẩm": viết một class mới, không sửa gì. Rất rẻ.
- **(b)** Cho mỗi mã một câu mô tả để hiện cho khách: phải sửa interface và cả bốn class.

```java
interface Discount {
    PriceBreakdown apply(...);
    String describe();            // thêm dòng này là cả bốn class ngừng biên dịch
}
```

Cùng một thiết kế mà yêu cầu này rẻ, yêu cầu kia đắt. Có cách nào rẻ cả hai không?

## 2. Khái niệm chính

### Loại và thao tác

Xem các loại mã như một cái bảng. Mỗi ô là một đoạn code:

| | `apply` | `describe` |
| --- | --- | --- |
| `Percent` | tính % | "Giảm 10%" |
| `Fixed` | trừ tiền | "Giảm 50000đ" |
| `FreeShip` | bỏ phí ship | "Miễn phí ship" |

- **Loại** là hàng, **thao tác** là cột.

### Expression Problem (bài toán mở rộng hai chiều)

- **Là gì:** gom code theo hàng thì thêm hàng rẻ, thêm cột đắt. Gom theo cột thì ngược lại. Không cách nào trong hai
  cách này rẻ cả hai chiều.

### Gom theo hàng: class (OOP)

- **Là gì:** mỗi loại một class, chứa mọi thao tác của nó. Thêm loại là thêm một class.

### Gom theo cột: sealed type và pattern matching (FP)

- **Là gì:** mỗi loại chỉ là dữ liệu. Mỗi thao tác là một hàm có `switch` trên các loại. Thêm thao tác là thêm một hàm.

### Sealed type (kiểu đóng)

- **Là gì:** interface ghi rõ chỉ những class nào được cài nó. Nhờ vậy compiler biết danh sách là đủ.

### Pattern matching (so khớp mẫu)

- **Là gì:** `switch` theo kiểu của object và lấy luôn dữ liệu bên trong ra.
- **Ví dụ:**

```java
sealed interface Discount permits Percent, Fixed, FreeShip { }

static String describe(Discount discount) {
    return switch (discount) {                              // không có default
        case Percent(long percent) -> "Giảm " + percent + "%";
        case Fixed(Money amount) -> "Giảm " + amount.amount() + "đ";
        case FreeShip() -> "Miễn phí ship";
    };
}
```

Thêm một loại vào `permits` mà quên ở đây thì không biên dịch được.

## 3. Áp dụng trong dự án

**Code thật không đổi.** Bài này viết cả hai cách trong `ExtensionStylesTest`, rồi làm cả yêu cầu (a) lẫn (b) trên mỗi
cách và đếm số chỗ phải sửa trong code cũ:

| Yêu cầu | Theo class (OOP) | Theo hàm (FP) |
| --- | --- | --- |
| (a) Thêm một loại mã | 0 | 3 |
| (b) Thêm thao tác mô tả | 5 | 0 |

Số liệu khớp với cái bảng ở mục 2: mỗi cách rẻ đúng một chiều.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| **OOP: giữ `interface Discount`** | Thêm loại mã không sửa code cũ | Thêm thao tác phải sửa mọi class |
| FP: `sealed interface` và các hàm `switch` | Thêm thao tác không sửa code cũ | Thêm loại mã phải sửa mọi `switch` |

**Chọn cách này vì:** nhìn vào các yêu cầu đã có, thứ hay được thêm là loại mã. Chưa ai yêu cầu thêm thao tác. Chi tiết
ở [ADR 04](../adr/04-F2-giu-interface-cho-discount.md).

## 5. Khi nào dùng, khi nào không

- **Dùng class khi:** danh sách loại còn dài ra, số thao tác ít và ổn định.
- **Dùng sealed type khi:** danh sách loại gần như cố định, mà liên tục có việc mới phải làm với chúng.
- **Không cần cả hai khi:** các loại không có cách xử lý riêng. `ErrorCode` có hàng chục mã lỗi nhưng chỉ là một `enum`.
- **Bẫy:** viết `default` trong `switch` trên sealed type. Có loại mới thì compiler im lặng, lỗi chỉ lộ ra lúc chạy.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Code thật | Interface `Discount` | Không đổi |
| Biết vì sao chọn và khi nào xem lại | Không | Có, trong ADR |

Không đổi gì cũng là một kết quả: lần sau không phải bàn lại từ đầu.

**Còn mở:** `Discount` đã có thêm thao tác thứ hai là `group()`. Nếu thêm vài thao tác nữa thì nên xem lại lựa chọn.

## 7. Tự kiểm tra

**Câu 1.** Phần mềm vẽ có đúng 3 hình (tròn, vuông, tam giác), và tháng nào cũng thêm việc mới: tính diện tích, xuất
SVG, tính chu vi. Chọn cách nào?

<details>
<summary>Đáp án</summary>

Sealed type và hàm. Loại cố định, thao tác hay thêm.

</details>

**Câu 2.** Cửa hàng thêm cổng thanh toán mới mỗi quý, còn việc cần làm luôn chỉ là "trừ tiền". Chọn cách nào?

<details>
<summary>Đáp án</summary>

Class sau một interface. Loại hay thêm, thao tác cố định.

</details>

**Câu 3.** Vì sao không nên viết `default` trong `switch` trên sealed type?

<details>
<summary>Đáp án</summary>

Vì `default` nhận luôn loại mới, nên compiler tưởng mọi thứ đã được xử lý và không nhắc chỗ còn thiếu.

</details>
