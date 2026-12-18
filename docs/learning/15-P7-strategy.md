# P7. Strategy

> **Plan:** [15-P7-strategy](../plans/15-P7-strategy.md) · **Nhóm:** Design pattern

**Nhớ một câu:** mỗi cách làm là một object; chọn một cái lúc chạy rồi dùng, không hỏi lại nó là cái nào.

## 1. Vấn đề

Khách được chọn cách giao: thường, nhanh, hoặc tới lấy. Bản code đầu tiên gom luật vào một class, nhưng hàm nào cũng
`if` theo tên:

```java
public static boolean isKnown(String method) {
    return method.equals("STANDARD") || method.equals("EXPRESS") || method.equals("PICKUP");
}
public static long fee(String method, int totalQuantity) {
    if (method.equals("EXPRESS")) { return 40000 + 5000L * totalQuantity; }
    if (method.equals("PICKUP")) { return 0; }
    return 30000;
}
public static long applyFreeship(String method, long fee) {
    if (method.equals("PICKUP")) { throw new RuntimeException("COUPON_NOT_APPLICABLE"); }
    if (method.equals("EXPRESS")) { return Math.max(0, fee - 30000); }
    return 0;
}
```

Thêm cách giao thứ tư phải sửa cả ba hàm. Quên ở `fee` thì không có lỗi gì, khách chỉ bị tính 30.000đ như giao thường.

## 2. Khái niệm chính

### Strategy (chiến lược)

- **Là gì:** có nhiều cách làm cùng một việc. Mỗi cách thành một object, tất cả cùng một interface, và chọn một cái lúc
  chạy.
- **Ví dụ:** đi làm bằng xe máy, xe buýt hay đi bộ. Đích như nhau, sáng nay chọn cách nào thì cứ thế mà đi.
- **Hệ quả:** `if` theo tên chỉ xảy ra một lần, lúc chọn. Sau đó chỉ gọi hàm của object đã chọn.

### Strategy và Open/Closed

- [Open/Closed](09-S2-open-closed.md) là **nguyên tắc**: thêm loại mới không sửa code cũ.
- Strategy là một **cách làm** để đạt nguyên tắc đó, khi thứ thay đổi là "cách tính" và có ai đó chọn nó.

### Strategy và State

- Cùng hình dạng, khác ý định. Strategy do **bên ngoài chọn** và đứng yên. [State](20-P10-state.md) thì **tự chuyển**
  sang trạng thái kế tiếp.

### Hỏi object, đừng hỏi tên của nó

- **Là gì:** không viết `if (method.name().equals("PICKUP"))` ở nơi dùng. Gọi một hàm và để object tự trả lời.
- **Vì sao:** hỏi tên thì chuỗi `if` chỉ dời từ chỗ này sang chỗ khác.

## 3. Áp dụng trong dự án

Mọi luật của một cách giao nằm trong một class. Interface ở `model/ShippingMethod.java`:

```java
public interface ShippingMethod {
    String name();
    Money fee(List<OrderLine> lines);
    Money feeWithFreeShip(Money fee);      // mã miễn ship làm gì với phí này
}
```

Giao nhanh (rút gọn):

```java
public record ExpressShipping() implements ShippingMethod {
    public Money fee(List<OrderLine> lines) { ... }          // 40.000 + 5.000 mỗi sản phẩm
    public Money feeWithFreeShip(Money fee) {
        return fee.minus(StandardShipping.FEE);              // chỉ giảm bằng phí giao thường
    }
}
```

`ShippingMethods` là nơi duy nhất liệt kê các cách giao và đổi tên thành object.

Quay lại tình huống ở mục 1: thêm cách giao thứ tư là viết một class và thêm nó vào danh sách. Thiếu một trong ba hàm là
không biên dịch được, nên không thể quên như trước. Mã `FREESHIP` chỉ gọi `shippingMethod.feeWithFreeShip(...)`, không
biết đang là cách nào.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Các hàm `if` theo tên | Một file, đọc một lượt | Ba hàm phải sửa cùng lúc, quên thì im lặng |
| Mỗi việc một `Map` từ tên sang hàm | Ngắn | Thêm vào `Map` này mà quên `Map` kia thì lúc chạy mới lỗi |
| **Mỗi cách giao một class** | Thiếu hàm là không biên dịch | Thêm 5 file |

**Chọn cách này vì:** mỗi cách giao có ba hàm phải đi cùng nhau. Cách dùng `Map` được so kỹ hơn ở
[F5](19-F5-ham-hay-object.md).

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** có vài cách làm cùng một việc, và lựa chọn chỉ biết được lúc chạy.
- **Không nên dùng khi:** chỉ có một cách. Trước yêu cầu này, phí ship là một hằng số, và như vậy là đúng.
- **Bẫy:** nơi dùng lại hỏi `instanceof` hoặc hỏi tên. Khi đó interface đang thiếu một hàm.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Hàm có `if` theo tên cách giao | 3 | 0 |
| Chỗ phải chạm khi thêm một cách giao | 3 hàm | 1 class mới và 1 phần tử trong danh sách |
| Bug sinh ra khi làm | 1 | 0 |
| Số file phải sửa hoặc thêm | 11 | 18 (6 file test) |

Strategy chỉ làm rẻ phần tính. Lưu lựa chọn vào giỏ, vào đơn và thêm lệnh mới vẫn phải viết đủ.

**Còn mở:** muốn tính phí theo cân nặng thì `OrderLine` phải biết cân nặng của sản phẩm, hiện chưa có.

## 7. Tự kiểm tra

**Câu 1.** Ứng dụng nén file cho chọn ZIP, RAR hoặc 7z. Đâu là strategy, và `if` nằm ở đâu?

<details>
<summary>Đáp án</summary>

Mỗi cách nén là một strategy có cùng hàm `compress(files)`. `if` chỉ nằm ở nơi đổi lựa chọn của người dùng thành object.

</details>

**Câu 2.** Trong `FreeShippingDiscount` có dòng `if (method.name().equals("PICKUP"))`. Sai ở đâu?

<details>
<summary>Đáp án</summary>

Luật của `PICKUP` bị đẩy ra ngoài class của nó. Thêm cách giao mới lại phải nhớ sửa ở đây. Nên để `PICKUP` tự trả lời
qua `feeWithFreeShip`.

</details>

**Câu 3.** Strategy khác Factory thế nào?

<details>
<summary>Đáp án</summary>

Factory lo việc chọn và tạo object. Strategy là các object có cách làm khác nhau. Hai thứ hay đi cùng nhau: factory tạo
ra strategy.

</details>
