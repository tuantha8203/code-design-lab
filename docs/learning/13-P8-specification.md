# P8. Specification

> **Plan:** [13-P8-specification](../plans/13-P8-specification.md) · **Nhóm:** Design pattern

**Nhớ một câu:** biến mỗi điều kiện thành một object, để ghép, dùng lẻ và hỏi lý do được.

## 1. Vấn đề

Bốn luật áp mã nằm trong một hàm, gặp lỗi đầu tiên là dừng:

```java
private static void checkUsable(CouponFacts facts, Money goodsAmount, LocalDate today) {
    if (today.isAfter(coupon.getExpiresOn())) throw new ShopException(ErrorCode.COUPON_EXPIRED);
    if (goodsAmount.isLessThan(coupon.getMinOrder())) throw new ShopException(ErrorCode.COUPON_MIN_ORDER_NOT_MET);
    if (facts.usedByCustomer() > 0) throw new ShopException(ErrorCode.COUPON_ALREADY_USED);
    if (facts.totalUses() >= coupon.getMaxUses()) throw new ShopException(ErrorCode.COUPON_USAGE_LIMIT_REACHED);
}
```

Hàm này không làm được hai việc:

- Mã vừa hết hạn vừa hết lượt thì chỉ báo được một lý do.
- Admin muốn lọc "mã còn hạn và còn lượt", tức là chỉ hai trong bốn luật, thì không dùng lại được.

Câu hỏi của bài này: hai việc đó có đáng để đổi cấu trúc không?

## 2. Khái niệm chính

### Specification (điều kiện thành object)

- **Là gì:** mỗi điều kiện nghiệp vụ là một object có tên, trả lời "thỏa hay không", và ghép được với nhau thành điều
  kiện lớn hơn.
- **Ví dụ:** bộ lọc khi tìm nhà: "dưới 5 triệu" **và** "gần trường". Mỗi bộ lọc dùng riêng được, ghép lại cũng được.
- **Trong code:**

```java
interface CouponRule {
    List<ErrorCode> violations(Context context);      // rỗng nghĩa là thỏa
    default CouponRule and(CouponRule other) { ... }  // ghép hai luật, gom mọi lý do
}

CouponRule usable = NOT_EXPIRED.and(MIN_ORDER_MET).and(FIRST_USE).and(HAS_REMAINING_USES);
CouponRule stillActive = NOT_EXPIRED.and(HAS_REMAINING_USES);      // dùng lại một phần
```

- **Dễ nhầm với:** [Chain of Responsibility](14-P9-chain-of-responsibility.md). Chuỗi đó có thứ tự và dừng ở chỗ chặn
  đầu tiên. Specification ghép tự do và có thể gom mọi lý do.

### `and`, `or`, `not`

- **Là gì:** các phép ghép điều kiện.
- **Lưu ý:** `and` thì gom lý do dễ dàng. `or` và `not` thì khó: "không phải (còn hạn)" mà sai thì báo khách lý do gì?

### Predicate

- **Là gì:** kiểu có sẵn trong Java cho hàm trả về đúng hoặc sai. Đây là Specification ở dạng đơn giản nhất, có sẵn
  `and`, `or`, `negate`.

## 3. Áp dụng trong dự án

**Code thật không đổi, vẫn dùng `checkUsable`.** Specification được viết thử trong `CouponRuleStylesTest` và so với code
thật trên cả 16 tổ hợp vi phạm: lỗi đầu tiên luôn giống nhau.

| Việc | `checkUsable` | Specification |
| --- | --- | --- |
| Báo lỗi đầu tiên | Được | Được |
| Báo mọi lý do | Không | Được |
| Dùng một phần các luật | Không | Được |
| Tìm các mã áp được cho giỏ này | Được, nhưng phải bắt exception | Được |

Vậy Specification trả lời được cả hai việc ở mục 1. Nhưng chưa có yêu cầu nào cần hai việc đó.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| **Giữ bốn `if` liền nhau** | 15 dòng, đọc một lượt là hiểu, thêm luật là thêm một `if` | Chỉ báo lỗi đầu tiên, không dùng lẻ được |
| Specification | Ghép tự do, gom mọi lý do | 24 dòng, thêm luật phải nhớ ghép `.and(...)` |

**Chọn cách này vì:** nỗi đau ban đầu là luật bị chép nhiều bản, và nó đã được chữa khi gom về một chỗ
([S1](03-S1-single-responsibility.md)). Khả năng mới thì chưa ai cần.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** cùng các điều kiện được ghép theo nhiều cách khác nhau, hoặc phải báo mọi lý do cùng lúc, ví dụ kiểm
  tra một form.
- **Không nên dùng khi:** vài điều kiện cố định, luôn chạy cùng nhau, và chỉ cần lỗi đầu tiên.
- **Bẫy:** quên rằng thứ tự các điều kiện cũng là một phần của yêu cầu, vì nó quyết định khách thấy lỗi nào trước.

## 6. Kết quả

| Chỉ số | `checkUsable` | Specification |
| --- | --- | --- |
| Số dòng | 15 | 24 |
| Chỗ phải sửa khi thêm luật thứ năm | 1 | 2 |

Bài học chính: trước khi áp một pattern, hỏi lại "nỗi đau đó bây giờ còn không?".

**Còn mở:** mã sai nhiều điểm thì khách chỉ thấy điểm đầu tiên. Xem lại khi có yêu cầu báo đủ lý do, hoặc khi admin cần
lọc mã.

## 7. Tự kiểm tra

**Câu 1.** Form đăng ký phải báo cùng lúc "thiếu email" và "mật khẩu quá ngắn". Bốn `if` có `throw` có làm được không?

<details>
<summary>Đáp án</summary>

Không. `throw` dừng ở lỗi đầu tiên. Cần mỗi luật trả về lỗi của nó rồi gom lại, đúng ý của Specification.

</details>

**Câu 2.** Viết bằng `Predicate` có sẵn thì mất gì so với `CouponRule` ở trên?

<details>
<summary>Đáp án</summary>

Mất lý do. `Predicate` chỉ trả về đúng hoặc sai, không biết luật nào không thỏa.

</details>

**Câu 3.** Vì sao học pattern này mà lại không dùng?

<details>
<summary>Đáp án</summary>

Vì chưa có yêu cầu nào cần khả năng nó thêm vào. Dùng thì chỉ thêm code để đọc. Biết nó tồn tại thì tới lúc cần sẽ nhận
ra.

</details>
