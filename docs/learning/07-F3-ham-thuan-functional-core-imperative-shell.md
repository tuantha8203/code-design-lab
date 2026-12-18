# F3. Hàm thuần: functional core, imperative shell

> **Plan:** [07-F3-ham-thuan-functional-core-imperative-shell](../plans/07-F3-ham-thuan-functional-core-imperative-shell.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** tách việc lấy dữ liệu khỏi việc suy nghĩ trên dữ liệu đó.

## 1. Vấn đề

Muốn test "khách đã dùng mã này rồi thì bị từ chối". Đó là một câu về con số: đã dùng 1 lần. Nhưng phải dựng cả một đơn
hàng giả:

```java
coupons.insert(aCoupon().build());                                  // kho mã giả
orders.insert(anOrder().by("alice").withCoupon(SALE10).build());    // kho đơn giả, tạo một đơn chỉ để đếm ra 1
PricingService pricing = new PricingService(coupons, orders, clock); // đồng hồ giả
pricing.price("alice", lines, SALE10);
```

Lý do là `PricingService` vừa suy nghĩ vừa đi lấy dữ liệu, xen kẽ từng dòng:

```java
Coupon coupon = couponRepository.findByCode(couponCode);             // lấy
if (LocalDate.now(clock).isAfter(coupon.getExpiresOn())) { ... }     // lấy rồi nghĩ
if (couponUsage.countByCustomerAndCoupon(customer, couponCode) > 0)  // lấy rồi nghĩ
```

Ca "còn đúng một lượt" cần tạo bốn đơn giả, nên chưa ai viết test cho nó.

## 2. Khái niệm chính

### Side effect (tác dụng phụ)

- **Là gì:** việc một hàm làm ngoài chuyện trả về kết quả: ghi database, gửi email, sửa biến bên ngoài, in ra màn hình.

### Pure function (hàm thuần)

- **Là gì:** hàm mà cùng đầu vào thì luôn ra cùng kết quả, và không có tác dụng phụ. Mọi thứ nó cần đều nằm trong tham
  số.
- **Ví dụ:** `Math.max(3, 5)` là thuần. `LocalDate.now()` không thuần, vì mai gọi lại ra khác.
- **Lợi ích:** test chỉ là truyền vào và so kết quả. Gặp bug thì có đầu vào là chạy lại được y hệt.
- **Dễ nhầm với:** hàm `static`. Hàm `static` vẫn gọi được database, lúc đó nó không thuần.

### Functional core, imperative shell (lõi thuần, vỏ lo việc bên ngoài)

- **Là gì:** chia code thành hai phần. **Lõi** là hàm thuần, chứa luật và phép tính. **Vỏ** đi lấy dữ liệu, gọi lõi, rồi
  lưu kết quả.
- **Ví dụ:** đầu bếp và người đi chợ. Đầu bếp chỉ nấu từ những gì có trên bàn, không tự chạy ra chợ giữa chừng.
- **Dễ nhầm với:** [Dependency Inversion](04-S5-dependency-inversion.md). Cách đó cho phép **thay** database bằng bản
  giả. Cách này làm cho phần tính **không cần** database, nên cũng không cần bản giả.

## 3. Áp dụng trong dự án

Lõi là `service/PriceCalculator.java`, không có repository, không có đồng hồ (rút gọn):

```java
public static PricedCart price(PricingInput input, CouponCombination combination, LocalDate today) {
    // kiểm tra luật, tính tiền; chỉ dùng những gì được truyền vào
}
```

`CouponFacts` gom mọi điều lõi cần biết về một mã:

```java
public record CouponFacts(Coupon coupon, int usedByCustomer, int totalUses) { }
```

Vỏ là `service/PricingService.java`: đọc mã, đếm lượt, xem ngày, rồi gọi lõi.

Quay lại tình huống ở mục 1: "khách đã dùng mã rồi" giờ là `new CouponFacts(coupon, 1, 1)`. "Còn đúng một lượt" với mã 5
lượt là `new CouponFacts(coupon, 0, 4)`. Không kho giả, không đơn giả.

`checkout` vẫn là vỏ, và như vậy là đúng: thu tiền, trừ kho, gửi email chính là mục đích của nó.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| OOP: service đọc dữ liệu lúc cần | Chỉ đọc thứ thật sự cần, một class | Test phải dựng 2 class giả và một đồng hồ |
| **FP: lõi thuần, vỏ lấy dữ liệu** | Test không cần class giả nào | Vỏ lấy hết dữ liệu trước, có khi thừa; phải đọc 2 class |

**Chọn cách này vì:** luật khuyến mãi là phần hay đổi và nhiều ca biên nhất, nên cần test nhanh và nhiều. Dữ liệu nó cần
thì ít và biết trước: một mã, hai con số, một ngày. Chi tiết ở [ADR 02](../adr/02-F3-tinh-gia-la-ham-thuan.md).

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** có nhiều luật hoặc phép tính đang nằm lẫn với việc đọc database, và biết trước cần dữ liệu gì.
- **Không nên dùng khi:** luật chỉ có một dòng, hoặc dữ liệu đắt mà chỉ thỉnh thoảng mới cần.
- **Bẫy:** cố biến mọi thứ thành hàm thuần. Thu tiền và gửi email vốn là tác dụng phụ, cứ để chúng ở vỏ.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Class giả để test luật mã | 2 | 0 |
| Test cho luật mã và phép tính | 10 | 30 |
| Thời gian chạy 20 test của lõi | — | khoảng 0,1 giây |
| Số truy vấn khi mã hết hạn | 1 | 3 |

Dòng cuối là cái giá: vỏ đếm lượt trước khi biết mã đã hết hạn.

**Còn mở:** vài test của vỏ trùng với test của lõi. Có thể bỏ bớt, chỉ giữ test cho việc lấy dữ liệu.

## 7. Tự kiểm tra

**Câu 1.** `int total(List<Integer> xs) { counter++; return sum(xs); }`, với `counter` là một field. Hàm này có thuần
không?

<details>
<summary>Đáp án</summary>

Không. Nó sửa `counter` bên ngoài, dù kết quả trả về luôn đúng.

</details>

**Câu 2.** Làm sao biến `boolean isExpired(Coupon c) { return LocalDate.now().isAfter(c.getExpiresOn()); }` thành hàm
thuần?

<details>
<summary>Đáp án</summary>

Đưa ngày vào tham số: `isExpired(Coupon c, LocalDate today)`. Ai gọi thì người đó xem đồng hồ.

</details>

**Câu 3.** Đã có kho giả rồi thì cần gì lõi thuần nữa?

<details>
<summary>Đáp án</summary>

Kho giả vẫn phải viết, phải nạp dữ liệu, và có thể cư xử khác bản thật. Lõi thuần bỏ hẳn những việc đó cho phần tính
toán.

</details>
