# CR3: Áp hai mã cùng lúc

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** P4 (Composite), P8 (Specification), S1 (Single Responsibility)

## Yêu cầu

Marketing chạy chương trình "giảm giá + miễn phí ship": khách được nhập **hai mã cùng lúc**.

### 1. Hai nhóm mã

| Nhóm              | Loại mã                        |
|-------------------|--------------------------------|
| Mã giảm tiền hàng | `PERCENT`, `FIXED`, `BUY2GET1` |
| Mã giảm ship      | `FREESHIP`                     |

### 2. Luật

1. Mỗi đơn tối đa 2 mã: **tối đa một mã giảm tiền hàng và một mã giảm ship**.
2. Hai mã cùng nhóm, nhập trùng một mã, hoặc hơn 2 mã → `ERROR COUPON_COMBINATION_NOT_ALLOWED` (mã lỗi mới).
3. Thứ tự áp dụng cố định, không phụ thuộc thứ tự nhập: mã giảm tiền trước, mã ship sau.
4. Đơn tối thiểu của mã ship được so với tiền hàng **sau khi** đã trừ mã giảm tiền.
5. Mỗi mã vẫn chịu đủ luật riêng: tồn tại, hạn dùng, đơn tối thiểu, mỗi khách một lần, giới hạn lượt. Một đơn dùng 2 mã
   thì tính là đã dùng cả 2, mỗi mã bị trừ một lượt.
6. Dùng một mã như cũ thì vẫn chạy y hệt.

### 3. Lệnh

```
cart show <khách> [mã1] [mã2]
checkout <khách> [mã1] [mã2]
```

### 4. Thứ tự kiểm tra

1. Tìm từng mã theo thứ tự nhập → `COUPON_NOT_FOUND`.
2. Kiểm tra tổ hợp một lần cho cả đơn → `COUPON_COMBINATION_NOT_ALLOWED`.
3. Sắp lại: mã giảm tiền trước, mã ship sau.
4. Mã giảm tiền: `EXPIRED` → `MIN_ORDER_NOT_MET` (so với `subtotal`) → `ALREADY_USED` → `USAGE_LIMIT_REACHED` → tính
   `discount`.
5. Mã ship: `EXPIRED` → `MIN_ORDER_NOT_MET` (so với `subtotal - discount`) → `ALREADY_USED` → `USAGE_LIMIT_REACHED` →
   `shipping = 0`.

### Ví dụ

Giỏ alice có 2 × SKU1 (tiền hàng 300.000đ). Có sẵn 4 mã: `SALE10` và `GIAM50K` (giảm tiền), `SHIP0` (miễn ship, không có
đơn tối thiểu), `SHIP300` (miễn ship, đơn tối thiểu 300.000đ).

| Lệnh                                                 | Kết quả                                                                   |
|------------------------------------------------------|---------------------------------------------------------------------------|
| `cart show alice SALE10 SHIP0`                       | `subtotal=300000 discount=30000 shipping=0 total=270000`                  |
| `cart show alice SHIP0 SALE10`                       | Giống trên                                                                |
| `cart show alice SALE10 GIAM50K`                     | `ERROR COUPON_COMBINATION_NOT_ALLOWED`                                    |
| `cart show alice SHIP0 SHIP0`                        | `ERROR COUPON_COMBINATION_NOT_ALLOWED`                                    |
| `cart show alice SALE10 SHIP300`                     | `ERROR COUPON_MIN_ORDER_NOT_MET` (sau SALE10 còn 270.000đ, dưới 300.000đ) |
| `cart show alice SHIP300`                            | `subtotal=300000 discount=0 shipping=0 total=300000`                      |
| `checkout alice SALE10 SHIP0` rồi `report discounts` | `SALE10 uses=1 discount=30000` / `SHIP0 uses=1 discount=0`                |
| Sau đơn trên, `checkout alice SHIP0`                 | `ERROR COUPON_ALREADY_USED`                                               |

### Test

Nested class `Cr3TwoCoupons`, có `@BeforeEach` riêng tạo sẵn 4 mã và giỏ của alice.

| Test                                      | Kiểm tra                                                                                |
|-------------------------------------------|-----------------------------------------------------------------------------------------|
| `moneyAndShipCoupon`                      | Một mã giảm tiền + một mã ship → cả hai cùng áp                                         |
| `inputOrderDoesNotMatter`                 | Nhập mã ship trước → kết quả giống nhập mã giảm tiền trước                              |
| `twoMoneyCouponsNotAllowed`               | Hai mã giảm tiền → `COUPON_COMBINATION_NOT_ALLOWED`                                     |
| `sameCouponTwiceNotAllowed`               | Nhập trùng một mã → `COUPON_COMBINATION_NOT_ALLOWED`                                    |
| `moreThanTwoCouponsNotAllowed`            | Ba mã → `COUPON_COMBINATION_NOT_ALLOWED`                                                |
| `unknownSecondCoupon`                     | Mã thứ hai không tồn tại → `COUPON_NOT_FOUND`                                           |
| `shipMinOrderCheckedAfterMoneyDiscount`   | Đơn tối thiểu của mã ship so với tiền hàng đã trừ giảm giá → `COUPON_MIN_ORDER_NOT_MET` |
| `shipMinOrderAloneIsMet`                  | Chỉ một mã ship, tiền hàng đủ tối thiểu → miễn ship                                     |
| `checkoutTwoCouponsAndReport`             | Checkout với 2 mã → `report discounts` có đủ 2 mã, mỗi mã 1 lượt                        |
| `shipCouponAlreadyUsedAfterCombinedOrder` | Sau đơn dùng 2 mã, dùng lại mã ship → `COUPON_ALREADY_USED`                             |

## Phân tích

### Luật tổ hợp không thay được `ALREADY_USED`

Hai luật nhìn theo hai hướng khác nhau:

| Kiểm tra       | Nhìn vào đâu | Câu hỏi                                     |
|----------------|--------------|---------------------------------------------|
| Tổ hợp         | Đơn đang đặt | Các mã nhập lần này có đi chung được không? |
| `ALREADY_USED` | Các đơn cũ   | Khách đã dùng mã này ở đơn trước chưa?      |

Bỏ `ALREADY_USED` thì khách chỉ cần ghép `SALE10` với một mã ship bất kỳ là dùng lại `SALE10` vô hạn lần. Luật tổ hợp là
luật **thêm vào**. 5 luật cũ **giữ nguyên** và chạy cho từng mã.

### Luật tổ hợp phải phủ đủ trường hợp

Không chỉ là "1 FREESHIP + 1 loại khác":

- 0 mã và 1 mã: hợp lệ.
- 2 mã: phải khác nhóm.
- Trùng mã: lỗi.
- Hơn 2 mã: lỗi.

### Lưu "đơn dùng mã nào" ở đâu

Bảng `orders` chỉ có một cột `coupon_code`.

| Cách                                                                                          | Vấn đề                                                                         |
|-----------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------|
| Thêm cột `coupon_code_2`                                                                      | Sau này cho dùng 3 mã lại phải thêm cột, và mọi câu truy vấn phải xét từng cột |
| **Bảng mới `order_coupons(order_id, coupon_code, discount)`**, mỗi mã của một đơn là một dòng | Thêm 1 bảng và 1 migration. Dùng 3 mã thì chỉ thêm dòng.                       |

Chọn bảng mới. Ba hàm đang đọc cột `orders.coupon_code` đều giả định "mỗi đơn một mã", nên phải chuyển sang đọc
`order_coupons`:

| Hàm                        | Dùng cho                                                                                   |
|----------------------------|--------------------------------------------------------------------------------------------|
| `countByCustomerAndCoupon` | Luật `ALREADY_USED`. Phải `JOIN` với `orders`, vì `order_coupons` không có cột `customer`. |
| `countByCoupon`            | Luật `USAGE_LIMIT_REACHED`                                                                 |
| `discountsByCoupon`        | Báo cáo `report discounts`                                                                 |

### Thứ tự áp dụng không có chỗ trong code cũ

Mã ship so đơn tối thiểu với `subtotal - discount`, nên phải xử lý mã giảm tiền trước. Khách nhập `SHIP0 SALE10` thì
code phải tự sắp lại. Khối `if` theo loại mã của CR1 không có khái niệm "trước / sau".

### Những điểm dễ bỏ sót

- **Migration phải chép dữ liệu cũ.** Các đơn cũ có `orders.coupon_code` phải được chép sang `order_coupons`. Nếu không,
  lịch sử dùng mã của chúng biến mất: khách dùng lại được, lượt không bị trừ, báo cáo thiếu.
- **Cột `orders.coupon_code` thành cột thừa.** Giữ lại nhưng không đọc, không ghi nữa (đơn mới để `NULL`). Xoá cột là
  bước "contract" của expand / migrate / contract, để sau.
- **`checkout` ghi thêm dữ liệu mà vẫn không có transaction.** Lưu đơn, lưu dòng hàng, lưu `order_coupons`, trừ kho, xoá
  giỏ: thêm một chỗ có thể "lưu nửa chừng".
- **Tất cả vẫn phải làm ở hai nơi** (`CartService`, `OrderService`), giống CR1 và CR2.

## Giải pháp đề xuất

### Migration `V6`

Tạo bảng `order_coupons(order_id, coupon_code, discount, PRIMARY KEY (order_id, coupon_code))`, rồi `INSERT ... SELECT`
chép mã của các đơn cũ từ `orders.coupon_code`.

### `OrderRepository`

- Thêm `insertCoupon(orderId, code, discount)`.
- `countByCustomerAndCoupon`, `countByCoupon`, `discountsByCoupon` chuyển sang đọc `order_coupons`.

### `CartService.showCart` và `OrderService.checkout`

Chữ ký đổi từ `String couponCode` sang `String[] couponCodes`. Khối "kiểm tra mã và tính tiền" được viết lại, giống nhau
ở cả hai:

1. Vòng lặp tìm từng mã → `NOT_FOUND`.
2. Hơn 2 mã → `COMBINATION_NOT_ALLOWED`.
3. Vòng lặp chia mã vào hai "ô" `moneyCoupon` / `shipCoupon`. Mã rơi vào ô đã có mã khác → `COMBINATION_NOT_ALLOWED`.
   Cách này bắt luôn cả trùng mã và hai mã cùng nhóm.
4. Khối mã giảm tiền (5 luật + tính `discount`), viết **trước**.
5. Khối mã ship (5 luật, đơn tối thiểu so với `subtotal - discount`, `shipping = 0`), viết **sau**.

Thứ tự áp dụng nằm ở **thứ tự các dòng code**. Cờ `freeShip` và nhánh `FREESHIP` của CR1 không còn nữa.

### `OrderService.checkout` (thêm)

- Ghi `null` vào `orders.coupon_code`.
- Lưu `order_coupons`: mã giảm tiền lưu kèm `discount`, mã ship lưu `0`.

### `ShopController`

Tách danh sách mã bằng `Arrays.copyOfRange(parts, 3, ...)` cho `cart show` và `Arrays.copyOfRange(parts, 2, ...)` cho
`checkout`.

## Chỗ phải sửa

| File                                 | Việc                                                                                          |
|--------------------------------------|-----------------------------------------------------------------------------------------------|
| `V6__create_order_coupons.sql` (mới) | Bảng `order_coupons`, chép dữ liệu cũ                                                         |
| `repository/OrderRepository.java`    | Thêm `insertCoupon`; 3 truy vấn đọc `order_coupons`                                           |
| `service/OrderService.java`          | Import; chữ ký; khối kiểm tra và tính tiền; ghi `null` vào `coupon_code`; lưu `order_coupons` |
| `service/CartService.java`           | Import; chữ ký; khối kiểm tra và tính tiền                                                    |
| `controller/ShopController.java`     | Import; nhánh `checkout`; nhánh `cart show`                                                   |
| `MainE2ETest.java`                   | Nested class `Cr3TwoCoupons` (10 test)                                                        |

## Cái giá còn lại

- **5 luật áp mã giờ bị chép 4 lần**: 2 khối (mã giảm tiền, mã ship) × 2 service. Thêm luật thứ sáu là sửa 4 nơi.
- **Thứ tự áp dụng mã là thứ tự các dòng code**, không phải dữ liệu hay một cấu trúc có tên. Muốn đổi thứ tự hay thêm
  nhóm mã thứ ba là phải viết lại cả khối.
- **Cột `orders.coupon_code` thừa** vẫn nằm trong bảng.
- **`checkout` thêm một bước ghi mà không có transaction.**
- **Danh sách mã là `String[]`, loại mã là `String`.** Nhóm của mã (giảm tiền / giảm ship) được suy ra từ chuỗi `type` ở
  2 nơi.

## Hướng lâu dài

- **P4 (Composite):** nhiều mã gộp thành một "mã tổng" có cùng cách dùng như một mã đơn. `showCart` và `checkout` không
  cần biết đơn có 1 hay 2 mã.
- **P8 (Specification):** luật tổ hợp và 5 luật của từng mã là các Specification ghép được, viết một lần, dùng cho cả
  hai nhóm mã và cả hai service.
- **S1 (Single Responsibility):** "kiểm tra mã và tính tiền" ra khỏi `CartService` và `OrderService`, về một chỗ duy
  nhất.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
Tests run: 52, Failures: 9
```

9 trên 10 test CR3 đỏ. Controller cũ chỉ nhận mã khi `parts.length == 4` (`cart show`) hoặc `== 3` (`checkout`). Lệnh có
2 mã bị coi là **không có mã nào**, trả về giá gốc mà không báo lỗi.

| Test                     | Vì sao đã xanh                         |
|--------------------------|----------------------------------------|
| `shipMinOrderAloneIsMet` | Chỉ dùng một mã, code cũ đã xử lý đúng |

### Sau khi sửa code

```
Tests run: 52, Failures: 0, Errors: 0
```

### Thống kê commit

Commit `1d63e3e` (`cr3: allow one money coupon and one ship coupon per order`). Lệnh: `git show --stat`

```
 src/main/java/io/github/tuantha8203/controller/ShopController.java  | 15 +++++----------
 src/main/java/io/github/tuantha8203/repository/OrderRepository.java | 21 ++++++++++++++++++---
 src/main/java/io/github/tuantha8203/service/CartService.java        | 81 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++----------------------
 src/main/java/io/github/tuantha8203/service/OrderService.java       | 84 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++---------------------
 src/main/resources/db/migration/V6__create_order_coupons.sql        | 11 +++++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                | 68 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 6 files changed, 224 insertions(+), 56 deletions(-)
```

### Số liệu

| Chỉ số                        | Giá trị                                                                                                                                                                                                                                                                                                              |
|-------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                       | 6: 4 file code cũ sửa + 1 migration + 1 test                                                                                                                                                                                                                                                                         |
| Số dòng                       | +224 -56                                                                                                                                                                                                                                                                                                             |
| Code cũ phải sửa              | `OrderService` 84 dòng đổi, `CartService` 81 dòng đổi, `OrderRepository` +18 -3, `ShopController` +5 -10 (tổng 4 file +145 -56)                                                                                                                                                                                      |
| Migration                     | +11                                                                                                                                                                                                                                                                                                                  |
| Test                          | +68 (10 test mới)                                                                                                                                                                                                                                                                                                    |
| Số chỗ phải sửa | 16: migration 1; `OrderService` 5 (import, chữ ký, khối kiểm tra và tính tiền, ghi `null` vào `coupon_code`, lưu `order_coupons`); `OrderRepository` 4 (3 truy vấn + `insertCoupon`); `CartService` 3 (import, chữ ký, khối kiểm tra và tính tiền); `ShopController` 3 (import, nhánh `checkout`, nhánh `cart show`) |
| Số bản sao của 5 luật áp mã   | 4 (2 khối × 2 service)                                                                                                                                                                                                                                                                                               |
| Bug                           | 0 bug mới. Giữa chừng có lúc 6 tính năng cũ hỏng cùng lúc (xem Ghi chú).                                                                                                                                                                                                                                             |
| Rủi ro                        | Luật áp mã 4 bản sao; cột `orders.coupon_code` thừa; `checkout` thêm một bước ghi mà không có transaction                                                                                                                                                                                                            |

### Ghi chú

- **CR lớn nhất tính tới CR3:** 16 chỗ sửa, gấp gần 3 lần CR1. Nguyên nhân chính không phải luật mới khó, mà là **giả
  định "mỗi đơn một mã" nằm rải ở mọi tầng**: lệnh dòng lệnh, chữ ký service, khối tính tiền, schema, 3 câu truy vấn,
  báo cáo (Shotgun Surgery).
- **Giữa chừng có lúc 6 tính năng cũ hỏng cùng lúc.** Sau khi làm migration và `OrderRepository`: `Failures: 15`. Phía
  đọc đã chuyển sang `order_coupons` nhưng phía ghi chưa ghi gì, nên 6 test cũ hỏng thêm: `couponOncePerCustomer`,
  `couponUsageLimitReached`, `discountsByCoupon`, `buy2Get1CheckoutAndReport`, `cartShowCouponAlreadyUsed`,
  `cartShowCouponUsageLimitReached`. Sau khi làm `OrderService` và nhánh `checkout`: `Failures: 7`, 6 test cũ và 2 test
  checkout CR3 xanh lại. Sau khi làm `CartService` và nhánh `cart show`: `Failures: 0`. Cùng một khái niệm "lượt dùng
  mã" mà phía đọc (3 truy vấn) và phía ghi (`checkout`) tách rời nhau.
- **5 luật áp mã giờ có 4 bản sao gần giống nhau.** Thêm luật thứ sáu là phải sửa 4 nơi (Duplicated Code).
- **Khối "kiểm tra mã và tính tiền" giờ là đoạn dài nhất của cả `showCart` lẫn `checkout`.** Thứ tự áp dụng được biểu
  diễn bằng thứ tự các dòng code trong khối đó (Long Method).
- **Lệnh có tham số thừa trước CR3 bị bỏ qua im lặng.** 2 mã bị coi là 0 mã. Đây là dạng lỗi nguy hiểm: sai mà không ai
  biết.
- **Danh sách mã là `String[]`, loại mã là `String`.** Nhóm mã được suy ra từ chuỗi `type` (Primitive Obsession).

## Sau refactor

Làm lại ở plan P4, trên nền đã có S1, F3, S2 và P1.

| Chỉ số                                         | Bản thô                                               | Sau refactor                                                                 |
|------------------------------------------------|-------------------------------------------------------|------------------------------------------------------------------------------|
| Số file                                        | 6: 4 code + 1 migration + 1 test                      | 29: 14 code cũ + 4 class mới + 1 migration + 10 file test                    |
| Số dòng                                        | +224 -56 (code cũ +145 -56)                           | +495 -85 (code cũ +121 -51)                                                  |
| Số đoạn code bị đổi (`git diff -U0`, trừ test) | 40                                                    | 50, trong đó 45 ở file cũ                                                    |
| Số bản sao của 5 luật áp mã                    | 4                                                     | 1 (`PriceCalculator.checkUsable`)                                            |
| Thêm luật áp mã thứ sáu tốn bao nhiêu chỗ      | 4 (2 khối × 2 service)                                | 1                                                                            |
| Thêm nhóm mã thứ ba                            | Viết lại cả khối, ở 2 service                         | 1 dòng trong `CouponGroup`; phần tính giá và luật tổ hợp không sửa           |
| Test cũ hỏng giữa chừng                        | 6 test của tính năng cũ                               | 1 test, vì chính test đó xóa bảng mà báo cáo không còn đọc                   |
| Bug / rủi ro                                   | 0 bug; luật 4 bản sao                                 | 0 bug; `checkout` vẫn không có transaction; cột `orders.coupon_code` thừa    |

**Làm CR3 trên code mới không rẻ hơn.** Số file nhiều gấp gần 5 lần. Giả định "mỗi đơn một mã" vẫn nằm ở mọi tầng, và
không plan nào trước đó xóa nó đi. Cái khác là kết quả: luật vẫn chỉ có một bản, nên lần đổi sau mới rẻ.

Dòng "số chỗ phải sửa" của bản thô (16) được đếm tay theo khối lớn, nên ở đây so bằng số đoạn trong `git diff` cho công
bằng.

Test migration (`OrderCouponsMigrationTest`) kiểm tra các đơn cũ không mất lượt dùng mã. Bản thô không có test này.
