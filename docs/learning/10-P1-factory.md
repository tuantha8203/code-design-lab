# P1. Factory

> **Plan:** [10-P1-factory](../plans/10-P1-factory.md) · **Nhóm:** Design pattern

**Nhớ một câu:** một chỗ duy nhất nhìn vào dữ liệu rồi quyết định tạo class nào.

## 1. Vấn đề

Admin gõ nhầm một chữ khi tạo mã miễn phí ship:

```
> coupon add TET FRESHIP ...
OK coupon TET
```

Chương trình nhận luôn. Tới lúc khách dùng mã thì được giảm 0đ, và không ai biết vì sao. Lý do nằm ở đoạn đổi tên loại
mã thành cách giảm giá, viết trong `Coupon`:

```java
return switch (type) {
    case "PERCENT" -> new PercentDiscount(value, maxDiscount);
    // ...
    default -> (before, lines) -> before;      // tên lạ thì cho qua, giữ nguyên giá
};
```

Ngoài ra `Coupon` phải sửa mỗi khi có loại mã mới, dù thông tin của một mã (hạn dùng, số lượt) không đổi gì.

## 2. Khái niệm chính

### Factory (nơi tạo object)

- **Là gì:** một chỗ duy nhất nhận dữ liệu và quyết định tạo class nào trong số các class cùng interface.
- **Ví dụ:** quầy tiếp nhận bệnh viện. Bạn nói triệu chứng, họ chỉ phòng. Bạn không cần biết có những phòng nào.
- **Vì sao cần:** database chỉ lưu được chữ `"FREESHIP"`, còn code cần object `FreeShippingDiscount`. Phải có ai đó đổi
  từ bên này sang bên kia.

### Factory khác composition root

- [Composition root](04-S5-dependency-inversion.md) (`Main`) lắp các service **một lần lúc khởi động**, và biết trước
  cần class nào.
- Factory được gọi **nhiều lần lúc đang chạy**, và phải nhìn dữ liệu mới biết cần class nào.

### Factory khác Builder

- Factory trả lời "tạo **class nào**?".
- [Builder](06-P2-builder.md) trả lời "điền **giá trị gì** vào một class đã biết?".

### Fail fast (báo lỗi sớm)

- **Là gì:** gặp dữ liệu sai thì báo ngay tại chỗ, không cho đi tiếp.
- **Ví dụ:** báo lỗi lúc admin gõ sai, thay vì để khách phát hiện sau một tuần.

## 3. Áp dụng trong dự án

`model/DiscountFactory.java`:

```java
final class DiscountFactory {
    static Discount create(String type, long value, Money maxDiscount) {
        return switch (type) {
            case "PERCENT" -> new PercentDiscount(value, maxDiscount);
            case "FIXED" -> new FixedDiscount(new Money(value));
            case "FREESHIP" -> new FreeShippingDiscount();
            case "BUY2GET1" -> new BuyTwoGetOneDiscount();
            default -> throw new IllegalArgumentException("Loại mã không tồn tại: " + type);
        };
    }
}
```

Constructor của `Coupon` gọi hàm này, nên không có đường nào tạo được một mã với loại lạ. Quay lại tình huống ở mục 1:
gõ `FRESHIP` giờ nhận ngay `ERROR INVALID_COUPON`.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Để `switch` trong `Coupon` | Không thêm file | `Coupon` phải sửa mỗi khi có loại mới |
| `Map` từ tên sang hàm tạo | Thêm loại là thêm một dòng dữ liệu | Với 4 loại thì khó đọc hơn mà không được gì thêm |
| **Class `DiscountFactory` với `switch`** | Một class đúng một việc, đọc thẳng | Thêm một file |

**Chọn cách này vì:** chỉ có 4 loại, `switch` là cách dễ đọc nhất.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** phải chọn class theo dữ liệu lúc chạy: một chuỗi trong database, một lựa chọn của người dùng.
- **Không nên dùng khi:** chỉ có một class để tạo. Viết `new` là đủ.
- **Bẫy:** nhánh `default` trả về một giá trị "cho qua". Lỗi gõ sai biến mất trong im lặng, đúng như mục 1.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Tạo mã với loại gõ sai | `OK`, mã giảm 0đ | `ERROR INVALID_COUPON` |
| File phải chạm khi thêm một loại mã | 2 | 2 |

Số file không giảm. Factory chỉ đổi file nào phải sửa: từ `Coupon` sang một class sinh ra cho việc đó.

Mã loại lạ đã lưu từ trước thì giờ báo `INTERNAL_ERROR` khi đọc lên. Chấp nhận, vì dữ liệu hỏng nên lộ ra.

**Còn mở:** `Coupon` vẫn giữ cả `type`, `value`, `maxDiscount` lẫn object `Discount` suy ra từ chúng, vì lúc lưu
database cần ba giá trị đầu.

## 7. Tự kiểm tra

**Câu 1.** `new ArrayList<>()` viết trong một hàm có cần đưa vào factory không?

<details>
<summary>Đáp án</summary>

Không. Đã biết chắc cần class nào, không có gì để chọn.

</details>

**Câu 2.** Vì sao `DiscountFactory` ném lỗi với loại lạ mà không trả về `null`?

<details>
<summary>Đáp án</summary>

`null` chỉ dời lỗi đi chỗ khác, và lúc nổ ra thì không còn biết nguyên nhân. Ném ngay thì thông báo nói rõ loại nào sai.

</details>

**Câu 3.** `Main` cũng tạo rất nhiều object. Nó có phải factory không?

<details>
<summary>Đáp án</summary>

Không. `Main` biết trước mọi class và chỉ lắp một lần. Factory chọn class theo dữ liệu, mỗi lần gọi có thể ra một class
khác.

</details>
