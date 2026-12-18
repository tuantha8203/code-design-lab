# CR4: Unit test cho phần tính giá, không cần database

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** S5 (Dependency Inversion), F3 (Hàm thuần), P2 (Builder), S4 (Interface Segregation)

## Yêu cầu

Muốn kiểm tra một thay đổi nhỏ trong cách tính tiền thì phải chạy cả bộ e2e: bật Docker, dựng PostgreSQL, migrate lại
cho từng test, gần 10 giây. Lead yêu cầu viết **unit test** cho phần tính giá.

### 1. Mục tiêu

- Tắt Docker vẫn chạy xanh.
- Chạy xong dưới 1 giây.

### 2. Ràng buộc

- Không dùng PostgreSQL, kể cả database trong bộ nhớ (H2).
- Không thêm thư viện mock (Mockito...).
- Test ổn định mọi ngày: trường hợp hết hạn không được phụ thuộc ngày thật trên máy.
- Không đổi hành vi: 52 test e2e vẫn xanh.
- Được sửa code chính nếu bắt buộc, ghi lại sửa gì và vì sao. Không thêm interface.

### Ví dụ

Các trường hợp phải kiểm tra:

| # | Trường hợp                                    | Kết quả mong đợi                                         |
|---|-----------------------------------------------|----------------------------------------------------------|
| 1 | Giỏ 2 × SKU1 (150.000đ), không mã             | `subtotal=300000 discount=0 shipping=30000 total=330000` |
| 2 | PERCENT 10%, trần 50.000đ, tiền hàng 300.000đ | `discount=30000`                                         |
| 3 | PERCENT 20%, trần 50.000đ, tiền hàng 300.000đ | `discount=50000` (chạm trần)                             |
| 4 | FIXED 500.000đ, tiền hàng 300.000đ            | `discount=300000` (không quá tiền hàng)                  |
| 5 | BUY2GET1, 7 × SKU1                            | `discount=300000`                                        |
| 6 | FREESHIP                                      | `shipping=0`                                             |
| 7 | SALE10 + SHIP300 (tối thiểu 300.000đ)         | `COUPON_MIN_ORDER_NOT_MET`                               |
| 8 | Mã hết hạn hôm qua                            | `COUPON_EXPIRED`                                         |
| 9 | Mã hết hạn hôm nay                            | Vẫn hợp lệ                                               |

### Test

File mới `CartServicePricingTest` (unit test, không cần database). Ngày "hôm nay" cố định là 15/06/2026.

| Test                                    | Kiểm tra     |
|-----------------------------------------|--------------|
| `noCoupon`                              | Trường hợp 1 |
| `percentCoupon`                         | Trường hợp 2 |
| `percentCouponCapped`                   | Trường hợp 3 |
| `fixedCouponLargerThanSubtotal`         | Trường hợp 4 |
| `buy2Get1`                              | Trường hợp 5 |
| `freeShip`                              | Trường hợp 6 |
| `shipMinOrderCheckedAfterMoneyDiscount` | Trường hợp 7 |
| `couponExpiredYesterday`                | Trường hợp 8 |
| `couponExpiringTodayIsValid`            | Trường hợp 9 |

## Phân tích

### Khó nghĩ ra cách test là một dấu hiệu

Nhìn vào code mà không biết bắt đầu từ đâu để gọi phần tính giá mà không có database. Bản thân điều này đã là một dữ
liệu: **code hiện tại khó test tới mức nghĩ ra cách test đã là khó.**

### Phần tính giá nằm ở đâu, cần gì để gọi

Nằm trong `CartService.showCart` (và một bản sao trong `OrderService.checkout`). Muốn gọi `showCart` phải có một
`CartService`, mà constructor của nó cần 4 repository cụ thể:

```
CartService
├── CartRepository     ── cần Database
├── ProductRepository  ── cần Database
├── CouponRepository   ── cần Database
└── OrderRepository    ── cần Database
```

Repository nào cũng là class JDBC thật, mọi method đều mở connection tới PostgreSQL.

### Code "chạm ra ngoài" ở những chỗ nào

| Lời gọi                                               | Đi đâu           |
|-------------------------------------------------------|------------------|
| `cartRepository.findByCustomer`                       | Database         |
| `productRepository.findBySku` (1–2 lần mỗi dòng hàng) | Database         |
| `couponRepository.findByCode` (mỗi mã)                | Database         |
| `orderRepository.countByCustomerAndCoupon` (mỗi mã)   | Database         |
| `orderRepository.countByCoupon` (mỗi mã)              | Database         |
| `LocalDate.now()` (mỗi mã)                            | Đồng hồ hệ thống |

Phần tính toán thật (cộng tiền, phần trăm, trần, mua 2 tặng 1, so đơn tối thiểu) chỉ là phép tính trên số. Nhưng nó bị
trộn lẫn với 6 loại lời gọi ra ngoài, nên không gọi riêng được.

### Các cách đã cân nhắc

| Cách                                                                    | Có làm được không                          | Cái giá                                                                                                                             |
|-------------------------------------------------------------------------|--------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| H2 / database trong bộ nhớ                                              | Bị cấm                                     | Vẫn là test SQL, không phải test logic                                                                                              |
| Mockito                                                                 | Bị cấm                                     | Thêm thư viện; test vẫn phải biết `showCart` gọi method nào                                                                         |
| **Kế thừa repository thật rồi override method** (Subclass and Override) | Được, vì class và method đều không `final` | Phải biết chính xác `showCart` gọi những method nào; `super(null)` cho `Database`; quên override là `NullPointerException` lúc chạy |
| Tách phần tính toán thành hàm thuần, nhận dữ liệu thường                | Được                                       | Chính là refactor (F3), để dành cho giai đoạn 2                                                                                     |

Chọn Subclass and Override.

### `LocalDate.now()`

Gọi thẳng trong `showCart`, test không thay được. Không sửa code chính thì trường hợp 9 chỉ chạy được bằng cách tạo mã
có hạn là "ngày thật hôm nay", và vẫn có thể đỏ nếu chạy đúng lúc nửa đêm.

## Giải pháp đề xuất

Dùng kỹ thuật **Subclass and Override** trong "Working Effectively with Legacy Code" (Michael Feathers): tạo một chỗ có
thể thay thế (*seam*) mà không thêm interface.

### `CartService` (code chính)

Thay 2 lời gọi `LocalDate.now()` bằng method `protected LocalDate today()`. Hành vi không đổi.

### `CartServicePricingTest` (test, file mới)

- 4 class giả `FakeCartRepository`, `FakeProductRepository`, `FakeCouponRepository`, `FakeOrderRepository`. Mỗi class kế
  thừa repository thật, gọi `super(null)`, override đúng các method mà `showCart` dùng (tổng 5 method), đọc dữ liệu từ
  `Map` / `List` trong bộ nhớ.
- `CartServiceAtFixedDate` kế thừa `CartService`, override `today()` trả về 15/06/2026.
- Hàm phụ `cart(...)`, `coupon(...)`, `assertError(...)` để chuẩn bị dữ liệu và kiểm tra lỗi.
- 9 test cho 9 trường hợp.

## Chỗ phải sửa

| File                                              | Việc                                                        |
|---------------------------------------------------|-------------------------------------------------------------|
| `service/CartService.java`                        | Thêm method `today()`; thay 2 lời gọi `LocalDate.now()`     |
| `service/CartServicePricingTest.java` (test, mới) | 4 repository giả, `CartServiceAtFixedDate`, hàm phụ, 9 test |

Không đụng `OrderService`, `Main`, controller, database.

## Cái giá còn lại

- **Test bị trói vào cách cài đặt.** Test phải biết `showCart` gọi đúng 5 method nào của repository.
- **`super(null)` là một cú lừa.** Mọi method khác của repository vẫn còn đó, gọi nhầm là `NullPointerException` lúc
  chạy, không phải lỗi biên dịch.
- **`checkout` không có unit test.** Bản sao luật áp mã trong `OrderService.checkout` không được bảo vệ.
- **Phải mở code chính ra sửa chỉ để test được thời gian.**
- **Kết quả là `long[]`**, test phải tự nhớ thứ tự subtotal / discount / shipping / total.
- **Khoảng 90 dòng chuẩn bị** cho vài phép tính trên số.

## Hướng lâu dài

- **F3 (functional core, imperative shell):** tách phần tính giá thành hàm thuần nhận giỏ, giá, các mã, số lượt đã dùng,
  ngày hôm nay, rồi trả về kết quả. Không I/O, test không cần làm giả gì.
- **S5 (Dependency Inversion):** service phụ thuộc interface nhỏ (`CouponStore`, `Clock`...), không phụ thuộc class JDBC
  cụ thể.
- **S4 (Interface Segregation):** phần tính giá chỉ cần vài method, không cần cả repository. Class giả chỉ phải làm đúng
  những gì được dùng.
- **P2 (Builder):** dựng dữ liệu test ngắn gọn thay vì từng dòng `put` / `add`.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

Không ghi lại. `CartServiceAtFixedDate` override `today()`, mà hàm này chưa tồn tại trước khi sửa `CartService`, nên
test và code chính được viết cùng lúc.

### Sau khi sửa code

Chạy khi đã tắt Docker (`docker compose stop`):

```
[INFO] Running io.github.tuantha8203.service.CartServicePricingTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.055 s
```

Chạy toàn bộ khi bật lại Docker (52 e2e + 9 unit):

```
Tests run: 61, Failures: 0, Errors: 0
```

### Thống kê commit

Commit `f9a71e1` (`cr4: unit tests for cart pricing without database`). Lệnh: `git show --stat`

```
 src/main/java/io/github/tuantha8203/service/CartService.java            |   9 ++++---
 src/test/java/io/github/tuantha8203/service/CartServicePricingTest.java | 204 +++++++++++++++++++++++
 2 files changed, 210 insertions(+), 3 deletions(-)
```

### Số liệu

| Chỉ số                        | Giá trị                                                                                       |
|-------------------------------|-----------------------------------------------------------------------------------------------|
| Số file                       | 2: 1 file code cũ sửa + 1 test mới                                                            |
| Số dòng                       | +210 -3                                                                                       |
| Code cũ phải sửa              | `CartService` +6 -3                                                                           |
| Test                          | +204 (9 test mới). Khoảng 90 dòng chỉ để chuẩn bị (5 class giả, hàm phụ).                     |
| Số chỗ phải sửa | 3: `CartService` 3 (thêm `today()`, đổi 2 lời gọi `LocalDate.now()`)                          |
| Số thứ phải làm giả           | 5: 4 repository + 1 `CartService` con (tổng 6 method bị override)                             |
| Thời gian chạy                | Unit: 0,055 giây, không cần Docker. E2e: khoảng 8 giây, cần Docker. Nhanh hơn khoảng 145 lần. |
| Bug                           | 0                                                                                             |
| Rủi ro                        | `checkout` không có unit test; class giả quên override thì `NullPointerException` lúc chạy    |

### Ghi chú

- **Mục tiêu đạt được, nhưng cái giá nằm ở chỗ khác.** Muốn kiểm tra vài phép tính trên số, phải dựng 5 class giả và hơn
  90 dòng chuẩn bị. Thời gian và database là hai đầu vào ẩn của phép tính giá (Hidden Dependency).
- **Test bị trói vào cách cài đặt.** Test phải biết `showCart` gọi đúng 5 method nào. Đổi cách `showCart` lấy dữ liệu
  (ví dụ gộp 2 câu `count` làm 1) là test vỡ, dù kết quả tính tiền không đổi (Inappropriate Intimacy).
- **`super(null)` là một cú lừa.** Kế thừa class JDBC thật chỉ để không dùng nó. Rủi ro này đã xảy ra thật ở CR10:
  `showCart` gọi thêm `findShippingMethod`, `FakeCartRepository` chưa override, và 8 trên 9 test này hỏng với
  `NullPointerException` (Refused Bequest).
- **Unit test xanh, nhưng `checkout` không được bảo vệ.** Cùng logic có bản sao trong `OrderService.checkout`. Hai bản
  có thể lệch nhau (đã xảy ra ở CR2) mà 9 unit test này không bao giờ biết. Muốn test `checkout` phải làm giả thêm
  `PaymentService`, `EmailService` và các method ghi của repository (Duplicated Code).
- **Phải mở code chính ra sửa chỉ để test được thời gian** (`today()`).
- **Kết quả là `long[]`.** Đọc `assertArrayEquals(new long[]{300000, 30000, 30000, 300000}, ...)` phải tự nhớ thứ tự
  subtotal / discount / shipping / total (Primitive Obsession).

## Sau refactor

Làm lại trên nhánh `refactor`, sau khi S5 đã tách interface và đưa `Clock` vào. Số liệu chỉ tính riêng CR4. Trường hợp 5,
6, 7 chưa làm, vì nhánh này chưa có mã `BUY2GET1` và `FREESHIP` (CR1) và chưa áp được hai mã (CR3).

| Chỉ số                             | Bản thô                       | Sau refactor                                                     |
|------------------------------------|-------------------------------|------------------------------------------------------------------|
| Số file                            | 2                             | 7, đều là file test mới                                          |
| Số dòng                            | +210 -3 (code cũ +6 -3)       | +423 (code cũ 0)                                                 |
| Số chỗ phải sửa                    | 3                             | 0 trong code chính; 7 file test mới                              |
| Dòng chuẩn bị trong test           | Khoảng 90                     | 197 dòng class giả, dùng chung cho mọi test                      |
| Số thứ phải làm giả                | 5 (6 method bị override)      | Tính giá: 2. `checkout`: 5                                       |
| Có unit test được `checkout` không | Không                         | Có (4 test)                                                      |
| Bug / rủi ro                       | 0 bug; `checkout` không có unit test; class giả dễ thiếu override | 0 bug; class giả thiếu method thì không biên dịch được; bản in-memory có thể cư xử khác bản JDBC |

Chạy khi đã tắt Docker: `PricingServiceTest` 10 test, `OrderServiceCheckoutTest` 4 test, mỗi class khoảng 0,01 giây.

Class giả dài hơn bản thô, một phần vì `OrderRepository` có 10 method mà phần tính giá chỉ cần 2.

**Sau S4** (tách `OrderRepository` thành `OrderRepository`, `CouponUsage`, `ReportQueries`):

| Chỉ số                                               | Sau S5 | Sau S4 |
|------------------------------------------------------|--------|--------|
| Dòng class giả                                       | 197    | 180    |
| Method giả chỉ để ném `UnsupportedOperationException` | 3      | 0      |
| Method về đơn hàng mà phần tính giá phải biết        | 10     | 2      |

**Sau P2** (thêm `CouponBuilder`, `OrderBuilder` trong `src/test`):

| Chỉ số                                             | Trước P2                                               | Sau P2                                  |
|----------------------------------------------------|--------------------------------------------------------|-----------------------------------------|
| Dựng mã hết hạn hôm qua                            | `coupon("PERCENT", 10, 0, TODAY.minusDays(1), 0, 100)` | `aCoupon().expiringOn(TODAY.minusDays(1)).build()` |
| Số giá trị phải nêu để dựng mã đó                  | 6                                                      | 1                                       |
| Chỗ trong test gọi `new Coupon(` hoặc `new Order(` (không tính class giả) | 3                               | 2, đều trong builder                    |

**Sau F3** (tách `PriceCalculator` thành hàm thuần):

| Chỉ số                                      | Trước F3 | Sau F3          |
|---------------------------------------------|----------|-----------------|
| Số thứ phải làm giả để test phép tính       | 2        | 0               |
| Unit test cho luật mã và phép tính          | 10       | 30              |
| Ca "lượt cuối cùng", "thứ tự báo lỗi"       | Chưa có  | Có, 4 test      |
