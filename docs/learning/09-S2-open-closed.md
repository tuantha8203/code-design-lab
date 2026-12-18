# S2. Open/Closed

> **Plan:** [09-S2-open-closed](../plans/09-S2-open-closed.md) · **Nhóm:** SOLID

**Nhớ một câu:** thêm loại mới bằng cách thêm code mới, không mở code đang chạy đúng ra sửa.

## 1. Vấn đề

Cửa hàng muốn thêm hai loại mã: `FREESHIP` (miễn phí ship) và `BUY2GET1` (mua 2 tặng 1). Code tính tiền giảm đang như
sau:

```java
private static Money discountOf(Coupon coupon, Money subtotal) {
    if (coupon.getType().equals("PERCENT")) { ... }
    if (coupon.getType().equals("FIXED")) { ... }
    return new Money(0);
}
```

Mỗi loại mới là thêm một `if` vào giữa hàm đang tính tiền đúng, và có thể làm hỏng các loại cũ.

Hơn nữa hai loại mới còn không vừa với hàm này: `BUY2GET1` cần từng dòng hàng chứ không chỉ tạm tính, còn `FREESHIP`
phải đổi phí ship chứ không phải tiền giảm.

## 2. Khái niệm chính

### Open/Closed Principle (nguyên tắc mở/đóng)

- **Là gì:** code nên **mở** để thêm hành vi mới, và **đóng** với việc sửa phần đang chạy đúng.
- **Ví dụ:** ổ cắm điện. Mua thêm quạt thì cắm vào, không phải đục tường đi lại dây.
- **Dễ nhầm với:** "không bao giờ được sửa code cũ". Sửa bug thì vẫn phải sửa. Nguyên tắc này nói về việc **thêm loại
  mới**.

### Đa hình (polymorphism)

- **Là gì:** gọi cùng một hàm, mỗi object tự làm theo cách của nó.
- **Ví dụ:** `discount.apply(...)`. Object là `PercentDiscount` thì tính phần trăm, là `FreeShippingDiscount` thì bỏ phí
  ship. Nơi gọi không cần `if`.

### Điểm mở rộng

- **Là gì:** chỗ cố ý chừa ra để cắm thứ mới vào, thường là một interface.
- **Phải chọn chiều:** mỗi điểm mở rộng chỉ làm rẻ **một** loại thay đổi. Ở đây thêm **loại mã** thì rẻ, nhưng thêm một
  **việc** cho mọi loại, ví dụ in mô tả, thì phải sửa mọi class. Chuyện này có riêng một bài:
  [F2](11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md).

## 3. Áp dụng trong dự án

Phần thay đổi nằm sau interface `model/Discount.java`:

```java
public interface Discount {
    PriceBreakdown apply(PriceBreakdown before, PricingInput input);   // nhận giá trước, trả về giá sau
    CouponGroup group();
}
```

Mỗi loại mã một class, ví dụ `FreeShippingDiscount` (rút gọn):

```java
public record FreeShippingDiscount() implements Discount {
    public PriceBreakdown apply(PriceBreakdown before, PricingInput input) {
        return new PriceBreakdown(before.subtotal(), before.discount(), input.shippingMethod().feeWithFreeShip(before.shipping()));
    }
}
```

`PriceCalculator` chỉ còn một dòng, không biết có những loại mã nào:

```java
PriceBreakdown after = facts.coupon().getDiscount().apply(price, input);
```

Quay lại tình huống ở mục 1: thêm `FREESHIP` là viết một class mới và một dòng ở nơi đổi chữ `"FREESHIP"` thành object.
`PriceCalculator` không đổi dòng nào. `apply` nhận cả dòng hàng và trả về cả bảng giá, nên vừa với cả bốn loại.

Hạn dùng và đơn tối thiểu giống nhau cho mọi loại, nên vẫn ở một chỗ chung, không đưa vào từng class.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Thêm `if` vào hàm cũ | Nhanh, ít file | Mỗi lần thêm là động vào code đang đúng |
| Interface trả về `Money` | Đơn giản | `FREESHIP` không vừa, vì nó đổi phí ship |
| **Interface nhận và trả về cả bảng giá** | Vừa cả bốn loại | Mỗi loại thêm một file |

**Chọn cách này vì:** loại mã là thứ được yêu cầu thêm nhiều nhất. Hình dạng interface lấy theo loại khó nhất, không
theo loại dễ nhất.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** đã có từ hai loại trở lên và còn thêm nữa, mỗi lần thêm lại chèn `if` vào cùng một chỗ.
- **Không nên dùng khi:** mới có một loại. Phí ship lúc này chỉ có một mức, nên chưa có interface.
- **Bẫy:** đoán trước chiều thay đổi. Đoán sai thì vừa thừa code vừa phải làm lại.

## 6. Kết quả

So lần thêm hai loại mã ở bản code đầu tiên với bản này:

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Dòng code thêm | 28 | 30 |
| Trong đó, dòng chèn vào code cũ | 28 | 2 |
| Số chỗ phải sửa trong code cũ | 6 | 1 |
| Bug sinh ra | 1 | 0 |

Code không ít đi. Cái được là gần như không chạm vào phần đang chạy đúng.

**Còn mở:** báo cáo mã giảm giá ghi `FREESHIP` giảm 0đ, nên admin không biết đã miễn bao nhiêu tiền ship.

## 7. Tự kiểm tra

**Câu 1.** Vẫn phải sửa một chỗ để đăng ký loại mới. Vậy có vi phạm nguyên tắc không?

<details>
<summary>Đáp án</summary>

Không đáng lo. Luôn phải có một nơi biết tên các loại. Mục tiêu là chỉ một nơi, chỉ thêm một dòng, và nơi đó không chứa
phép tính.

</details>

**Câu 2.** Trang web có một cách đăng nhập duy nhất. Có nên tạo sẵn `interface LoginMethod` không?

<details>
<summary>Đáp án</summary>

Chưa. Chưa biết cách thứ hai cần gì, nên hình dạng interface chỉ là đoán. Đợi có yêu cầu thật.

</details>

**Câu 3.** Muốn mỗi loại mã in ra được một câu mô tả. Thiết kế này có làm việc đó rẻ không?

<details>
<summary>Đáp án</summary>

Không. Phải thêm một hàm vào interface rồi sửa cả bốn class. Thiết kế này chỉ làm rẻ việc thêm loại.

</details>
