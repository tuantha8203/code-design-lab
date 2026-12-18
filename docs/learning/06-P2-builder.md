# P2. Builder

> **Plan:** [06-P2-builder](../plans/06-P2-builder.md) · **Nhóm:** Design pattern

**Nhớ một câu:** chỉ nêu những gì bạn quan tâm, phần còn lại đã có giá trị mặc định.

## 1. Vấn đề

Đọc dòng này trong một test và thử đoán nó kiểm tra điều gì:

```java
coupon("PERCENT", 10, 0, TODAY.minusDays(1), 0, 100);
```

Test muốn nói "mã hết hạn hôm qua". Nhưng phải nêu đủ 6 giá trị, trong đó 5 cái không liên quan, và không biết số nào là
gì.

`Order` còn khó hơn, 10 giá trị:

```java
new Order(0, customer, "PAID", CODE, new Money(300000), new Money(0), new Money(30000), new Money(330000), TODAY, List.of());
```

Bốn `Money` đứng cạnh nhau, đổi chỗ hai cái vẫn biên dịch được. Và thêm một field vào `Order` là phải sửa mọi test có
dòng này.

## 2. Khái niệm chính

### Builder (bộ dựng)

- **Là gì:** một object phụ dùng để dựng object chính từng bước. Mỗi bước đặt một giá trị, bước cuối `build()` tạo ra
  object thật.
- **Ví dụ:** gọi trà sữa: "ít đường, thêm trân châu". Cỡ ly, loại trà, lượng đá không nói thì quán lấy mặc định.
- **Dễ nhầm với:** Factory. Factory chọn **class nào** để tạo. Builder đã biết class, nó lo việc **điền các giá trị**.

### Giá trị mặc định

- **Là gì:** giá trị có sẵn cho mọi thứ người gọi không nêu ra.
- **Ví dụ:** mã mặc định giảm 10%, còn hạn, không cần đơn tối thiểu, 100 lượt.
- **Luật khi viết test:** kết quả phụ thuộc vào giá trị nào thì phải nêu giá trị đó, kể cả khi nó trùng với mặc định.

### Fluent interface (gọi nối tiếp)

- **Là gì:** mỗi hàm trả về `this`, nên gọi nối nhau được thành một câu dễ đọc.
- **Ví dụ:** `aCoupon().percent(20).maxDiscount(50000).build()`.

## 3. Áp dụng trong dự án

`CouponBuilder` nằm trong `src/test/.../builder/` (rút gọn):

```java
public class CouponBuilder {
    private long value = 10;                                  // mặc định
    private LocalDate expiresOn = LocalDate.of(2099, 12, 31);

    public static CouponBuilder aCoupon() {
        return new CouponBuilder();
    }

    public CouponBuilder expiringOn(LocalDate date) {
        this.expiresOn = date;
        return this;                                          // để gọi nối tiếp
    }

    public Coupon build() {
        return new Coupon(code, type, value, maxDiscount, expiresOn, minOrder, maxUses);  // constructor thật
    }
}
```

Dòng khó hiểu ở mục 1 thành:

```java
aCoupon().expiringOn(TODAY.minusDays(1)).build()
```

Chỉ còn đúng một điều test muốn nói. `build()` gọi constructor thật, nên mã sai vẫn bị từ chối như bình thường. Thêm một
field vào `Coupon` thì chỉ sửa builder.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Gọi thẳng constructor | Không thêm code | Nhiều giá trị không liên quan, dễ đổi chỗ |
| Hàm phụ `coupon(type, value, ...)` | Ngắn hơn một chút | Vẫn phải nêu đủ, vẫn không biết số nào là gì |
| **Builder trong test** | Đọc là hiểu, thêm field chỉ sửa một chỗ | 110 dòng code cho hai builder |

**Chọn cách này vì:** hai object này có nhiều field và được dựng ở rất nhiều test.

Code chính thì không dùng builder. Ở đó `Order` dài vì chứa bốn số tiền rời, nên cách chữa đúng là gom chúng thành một
object `PriceBreakdown`. Việc này làm sau đó, trong [P7](15-P7-strategy.md).

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** object có nhiều field, và mỗi nơi tạo chỉ quan tâm tới vài cái.
- **Không nên dùng khi:** object nhỏ. `new Money(5000)` đã rõ, thêm builder chỉ dài hơn.
- **Bẫy:**
    - Quên một field bắt buộc thì compiler không nhắc, khác với constructor. Trong test có mặc định che; trong code
      chính đó là rủi ro thật.
    - Builder làm thay việc của class thật nên che mất bug. Nếu `OrderBuilder` tự chép danh sách hàng thì test "`Order`
      có chép danh sách không" luôn xanh, kể cả khi `Order` quên chép.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số giá trị phải nêu cho "mã hết hạn hôm qua" | 6 | 1 |
| Số giá trị phải nêu cho "đơn của bob có dùng mã" | 10 | 2 |
| Dòng code builder | 0 | 110 |

Lợi ích là dễ đọc, không phải ngắn hơn. Nó chỉ đáng khi có nhiều test dùng.

**Còn mở:** không.

## 7. Tự kiểm tra

**Câu 1.** Test kiểm tra "giảm 10% của 300.000 là 30.000". Mặc định của builder đã là 10%. Có cần viết `.percent(10)`
không?

<details>
<summary>Đáp án</summary>

Có. Kết quả 30.000 phụ thuộc vào 10%. Không nêu ra thì người đọc không hiểu số 30.000 ở đâu, và ai đổi mặc định thì test
đỏ khó hiểu.

</details>

**Câu 2.** Vì sao `build()` nên gọi constructor thật thay vì gán thẳng vào các field?

<details>
<summary>Đáp án</summary>

Để mọi kiểm tra trong constructor vẫn chạy. Không thì builder tạo được object sai mà code thật không bao giờ tạo được.

</details>

**Câu 3.** `Point(int x, int y)` có cần builder không?

<details>
<summary>Đáp án</summary>

Không. Hai giá trị, tên đã rõ, gọi constructor là đủ.

</details>
