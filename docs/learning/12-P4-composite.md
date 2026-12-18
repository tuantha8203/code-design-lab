# P4. Composite

> **Plan:** [12-P4-composite](../plans/12-P4-composite.md) · **Nhóm:** Design pattern

**Nhớ một câu:** làm cho một nhóm dùng được y hệt như một phần tử.

## 1. Vấn đề

Yêu cầu mới: một đơn được dùng hai mã cùng lúc, một mã giảm tiền và một mã miễn ship. Code đang tin rằng mỗi đơn chỉ có
một mã, ở mọi tầng.

Cách làm thẳng tay ở bản code đầu tiên là chép cả đoạn kiểm tra cho mã thứ hai:

```java
if (moneyCoupon != null) {
    if (LocalDate.now().isAfter(moneyCoupon.getExpiresOn())) { ... }
    if (subtotal < moneyCoupon.getMinOrder()) { ... }
    // thêm 2 luật nữa, rồi tính tiền giảm
}
if (shipCoupon != null) {
    if (LocalDate.now().isAfter(shipCoupon.getExpiresOn())) { ... }        // chép lại
    if (subtotal - discount < shipCoupon.getMinOrder()) { ... }            // chép lại
    // ...
}
```

Đoạn này có ở cả `cart show` lẫn `checkout`, nên các luật áp mã có tới 4 bản.

## 2. Khái niệm chính

### Composite (nhóm hợp thành)

- **Là gì:** một nhóm object cài cùng interface với từng object bên trong, nên người gọi không phân biệt đang cầm một
  hay nhiều.
- **Ví dụ:** thư mục trên máy tính. Bấm "xem dung lượng" trên một file hay một thư mục đều được, thư mục tự cộng các
  file bên trong.
- **Trong code:**

```java
record CombinedDiscount(List<Discount> parts) implements Discount {
    public PriceBreakdown apply(PriceBreakdown before, PricingInput input) {
        PriceBreakdown price = before;
        for (Discount part : parts) {
            price = part.apply(price, input);      // kết quả của mã này là đầu vào của mã sau
        }
        return price;
    }
}
```

- **Dễ nhầm với:** một `List` thường. `List` thì người gọi phải tự lặp. Composite thì người gọi chỉ gọi `apply` như với
  một mã.

### Điều kiện để dùng được

- Hàm của interface phải **gộp được kết quả**. Ở đây được, vì `apply` nhận và trả về cùng kiểu `PriceBreakdown`.

## 3. Áp dụng trong dự án

**Composite không được đưa vào code thật.** Nó được viết thử trong `CompositeDiscountTest`, và lộ ra hai chỗ không vừa:

- Đơn tối thiểu của mã ship phải so với tiền hàng **sau khi đã trừ** mã giảm tiền. Phải kiểm tra **xen giữa** hai lần
  giảm, mà Composite thì áp một mạch.
- `Discount` có hàm `group()` trả lời "mã này thuộc nhóm tiền hay nhóm ship?". Một nhóm gồm cả hai thì không trả lời
  được.

Code thật giữ lại ý tưởng "không phân biệt một hay nhiều", nhưng bằng một vòng lặp trong `PriceCalculator.price` (rút
gọn):

```java
for (CouponFacts facts : combination.coupons()) {
    checkUsable(facts, price.subtotal().minus(price.discount()), today);   // kiểm tra trên tiền còn lại
    price = facts.coupon().getDiscount().apply(price, input);
}
```

Không mã, một mã, hai mã đi chung một đường, nên luật áp mã chỉ còn một bản. `CouponCombination` giữ luật "mỗi nhóm tối
đa một mã" ngay trong constructor và tự xếp mã tiền lên trước, nên không ai tạo được một tổ hợp sai.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Chép đoạn kiểm tra cho mã thứ hai | Làm được ngay | Luật có 4 bản |
| Composite `CombinedDiscount` | Người gọi không đổi gì | Không kiểm tra xen giữa được |
| **Danh sách mã và vòng lặp** | Kiểm tra xen giữa được, không có mã thì danh sách rỗng, bỏ được `null` | Phải sửa mọi nơi đang tin là "một mã" |

**Chọn cách này vì:** yêu cầu đòi đúng thứ mà Composite không làm được.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** dữ liệu có dạng cây, nhóm chứa nhóm (thư mục, menu, sơ đồ tổ chức), và muốn xử lý một phần tử hay cả
  nhóm như nhau.
- **Không nên dùng khi:** không bao giờ có nhiều phần tử, hoặc giữa các phần tử còn việc khác phải làm, như ở đây.
- **Bẫy:** để luật "cái nào đi được với cái nào" lẫn vào phần tính toán. Nên kiểm tra luật đó lúc tạo nhóm.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số bản của các luật áp mã | 4 | 1 |
| Chỗ phải sửa khi thêm một luật | 4 | 1 |
| Số file phải sửa để cho phép hai mã | 6 | 29 (10 file test) |

Dòng cuối cho thấy đổi từ "một" thành "nhiều" là đổi một giả định nằm ở mọi tầng. Không pattern nào làm việc đó rẻ đi.

**Còn mở:** `PercentDiscount` ghi đè tiền giảm thay vì cộng thêm. Hiện đúng vì mỗi đơn chỉ có một mã giảm tiền; cho hai
mã thì phải sửa.

## 7. Tự kiểm tra

**Câu 1.** Menu có mục và nhóm mục, nhóm chứa được nhóm con. Muốn tính tổng giá của bất kỳ phần nào. Có hợp với
Composite không?

<details>
<summary>Đáp án</summary>

Rất hợp. Cả mục và nhóm cùng có `price()`, nhóm cộng giá các phần bên trong, kể cả nhóm con.

</details>

**Câu 2.** `CombinedDiscount(List.of())` trả về gì khi gọi `apply`?

<details>
<summary>Đáp án</summary>

Trả về nguyên `before`. Nhóm rỗng không giảm gì, nên không cần `if (không có mã)`.

</details>

**Câu 3.** Vì sao Composite không đáp ứng được yêu cầu hai mã ở đây?

<details>
<summary>Đáp án</summary>

Vì giữa hai lần giảm phải kiểm tra đơn tối thiểu của mã ship trên số tiền còn lại, mà `apply` của nhóm chạy liền một
mạch.

</details>
