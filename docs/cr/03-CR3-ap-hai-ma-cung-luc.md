# CR3 — Áp hai mã cùng lúc

> **Nhánh:** `naive-cr` · **Nhật ký tổng:** [../nhat-ky-dau.md](../nhat-ky-dau.md) ·
> **Plan liên quan:** P4 (Composite), P8 (Specification), S1 (Single Responsibility)

## Yêu cầu

Marketing chạy chương trình "giảm giá + miễn phí ship": khách được nhập **hai mã cùng lúc**.

| Nhóm              | Loại mã                        |
|-------------------|--------------------------------|
| Mã giảm tiền hàng | `PERCENT`, `FIXED`, `BUY2GET1` |
| Mã giảm ship      | `FREESHIP`                     |

Luật:

1. Mỗi đơn tối đa 2 mã: **tối đa một mã giảm tiền hàng và một mã giảm ship**.
2. Hai mã cùng nhóm, nhập trùng một mã, hoặc hơn 2 mã → `ERROR COUPON_COMBINATION_NOT_ALLOWED`
   (mã lỗi mới).
3. Thứ tự áp dụng cố định, không phụ thuộc thứ tự nhập: mã giảm tiền trước, mã ship sau.
4. Đơn tối thiểu của mã ship so với tiền hàng **sau khi** đã trừ mã giảm tiền.
5. Mỗi mã vẫn chịu đủ luật riêng: tồn tại, hạn dùng, đơn tối thiểu, mỗi khách một lần, giới hạn
   lượt. Một đơn dùng 2 mã thì tính là đã dùng cả 2, mỗi mã bị trừ một lượt.
6. Một mã như cũ vẫn chạy y hệt.

Lệnh:

```
cart show <khách> [mã1] [mã2]
checkout <khách> [mã1] [mã2]
```

Thứ tự kiểm tra:

1. Tìm từng mã theo thứ tự nhập → `COUPON_NOT_FOUND`.
2. Kiểm tra tổ hợp một lần cho cả đơn → `COUPON_COMBINATION_NOT_ALLOWED`.
3. Sắp lại: mã giảm tiền trước, mã ship sau.
4. Mã giảm tiền: `EXPIRED` → `MIN_ORDER_NOT_MET` (so với `subtotal`) → `ALREADY_USED` →
   `USAGE_LIMIT_REACHED` → tính `discount`.
5. Mã ship: `EXPIRED` → `MIN_ORDER_NOT_MET` (so với `subtotal - discount`) → `ALREADY_USED` →
   `USAGE_LIMIT_REACHED` → `shipping = 0`.

Ví dụ (giỏ alice có 2 cái SKU1, subtotal 300000):

| Lệnh                                                 | Kết quả                                                           |
|------------------------------------------------------|-------------------------------------------------------------------|
| `cart show alice SALE10 SHIP0`                       | `subtotal=300000 discount=30000 shipping=0 total=270000`          |
| `cart show alice SHIP0 SALE10`                       | Giống trên                                                        |
| `cart show alice SALE10 GIAM50K`                     | `ERROR COUPON_COMBINATION_NOT_ALLOWED`                            |
| `cart show alice SHIP0 SHIP0`                        | `ERROR COUPON_COMBINATION_NOT_ALLOWED`                            |
| `cart show alice SALE10 SHIP300`                     | `ERROR COUPON_MIN_ORDER_NOT_MET` (sau SALE10 còn 270000 < 300000) |
| `cart show alice SHIP300`                            | `subtotal=300000 discount=0 shipping=0 total=300000`              |
| `checkout alice SALE10 SHIP0` rồi `report discounts` | `SALE10 uses=1 discount=30000` / `SHIP0 uses=1 discount=0`        |
| Sau đơn trên, `checkout alice SHIP0`                 | `ERROR COUPON_ALREADY_USED`                                       |

Test: nested class `Cr3TwoCoupons` trong `MainE2ETest` (10 test, có `@BeforeEach` riêng tạo sẵn 4
mã và giỏ của alice):

| Nhóm                      | Test                                                                                     |
|---------------------------|------------------------------------------------------------------------------------------|
| Hai mã hợp lệ             | `moneyAndShipCoupon`, `inputOrderDoesNotMatter`                                          |
| Luật tổ hợp               | `twoMoneyCouponsNotAllowed`, `sameCouponTwiceNotAllowed`, `moreThanTwoCouponsNotAllowed` |
| Tìm mã, thứ tự áp dụng    | `unknownSecondCoupon`, `shipMinOrderCheckedAfterMoneyDiscount`, `shipMinOrderAloneIsMet` |
| Lưu trữ (`order_coupons`) | `checkoutTwoCouponsAndReport`, `shipCouponAlreadyUsedAfterCombinedOrder`                 |

## Giải pháp mình nghĩ ra trước khi code

- `checkout` và `showCart` hiện chỉ nhận `String couponCode`. Đổi thành `String[]`, đổi chữ ký
  hàm.
- Thêm kiểm tra: hai mã thì phải có một mã `FREESHIP` và một mã thuộc `PERCENT`, `FIXED`,
  `BUY2GET1`.
- Lưu trữ: chọn tạo bảng mới `order_coupons(order_id, coupon_code, discount)`, mỗi mã của một
  đơn là một dòng. Lý do: sau này cho dùng 3 mã thì chỉ thêm dòng, không phải thêm cột. Các câu
  đếm lượt dùng mã phải đổi theo.

## Những gì giải pháp ban đầu bỏ sót hoặc hiểu sai

**a) Ban đầu định thay `COUPON_ALREADY_USED` bằng luật tổ hợp.** Sai. Hai luật nhìn theo hai
hướng khác nhau:

| Kiểm tra       | Nhìn vào đâu | Câu hỏi                                     |
|----------------|--------------|---------------------------------------------|
| Tổ hợp         | Đơn đang đặt | Các mã nhập lần này có đi chung được không? |
| `ALREADY_USED` | Các đơn cũ   | Khách đã dùng mã này ở đơn trước chưa?      |

Bỏ `ALREADY_USED` thì khách chỉ cần ghép `SALE10` với một mã ship bất kỳ là dùng lại `SALE10`
vô hạn lần. Luật tổ hợp là **thêm vào**; 5 luật cũ **giữ nguyên**, chạy cho từng mã.

**b) Luật tổ hợp cần đủ trường hợp,** không chỉ "1 FREESHIP + 1 loại khác": 0 mã và 1 mã hợp
lệ; 2 mã phải khác nhóm; trùng mã báo lỗi; hơn 2 mã báo lỗi.

**c) Ban đầu chưa nghĩ tới lưu trữ.** Bảng `orders` chỉ có một cột `coupon_code`. Ba chỗ đang
đọc cột đó đều giả định "mỗi đơn một mã":

| Method                     | Dùng cho                   |
|----------------------------|----------------------------|
| `countByCustomerAndCoupon` | Luật `ALREADY_USED`        |
| `countByCoupon`            | Luật `USAGE_LIMIT_REACHED` |
| `discountsByCoupon`        | Báo cáo `report discounts` |

Sau CR3 cả ba phải đọc `order_coupons`. `countByCustomerAndCoupon` phải `JOIN` với `orders` vì
`order_coupons` không có cột `customer`.

**d) Thứ tự áp dụng không có chỗ trong code cũ.** Mã ship so đơn tối thiểu với
`subtotal - discount`, nên phải xử lý mã giảm tiền trước. Khách nhập `SHIP0 SALE10` thì code phải
tự sắp lại. Khối `if` theo loại mã cũ không có khái niệm "trước / sau".

**e) Migration phải chép dữ liệu cũ.** Các đơn cũ có `orders.coupon_code` phải được chép sang
`order_coupons`, nếu không lịch sử dùng mã của chúng biến mất (khách dùng lại được, lượt không bị
trừ, báo cáo thiếu).

**f) Cột `orders.coupon_code` thành cột thừa.** Giữ lại nhưng không đọc, không ghi nữa (đơn mới
để `NULL`). Xoá cột là bước "contract" của expand / migrate / contract, để sau.

**g) Checkout ghi thêm dữ liệu mà vẫn không có transaction.** Lưu đơn, lưu dòng hàng, lưu
`order_coupons`, trừ kho, xoá giỏ: thêm một chỗ có thể "lưu nửa chừng".

**h) Và tất cả vẫn phải làm ở hai nơi** (`CartService`, `OrderService`), giống CR1 và CR2.

## Cách đã làm

Trong mỗi service, khối "kiểm tra mã và tính tiền" được viết lại:

1. Vòng lặp tìm từng mã → `NOT_FOUND`.
2. Hơn 2 mã → `COMBINATION_NOT_ALLOWED`.
3. Vòng lặp chia mã vào hai "ô" `moneyCoupon` / `shipCoupon`; mã rơi vào ô đã có người →
   `COMBINATION_NOT_ALLOWED` (bắt luôn trùng mã và hai mã cùng nhóm).
4. Khối mã giảm tiền (5 luật + tính `discount`), viết **trước**.
5. Khối mã ship (5 luật, đơn tối thiểu so với `subtotal - discount`, `shipping = 0`), viết **sau**.

Thứ tự áp dụng nằm ở **thứ tự các dòng code**. Cờ `freeShip` và nhánh `FREESHIP` của CR1 biến
mất. Controller tách mã bằng `Arrays.copyOfRange(parts, 3, ...)` cho `cart show` và
`Arrays.copyOfRange(parts, 2, ...)` cho `checkout`.

## Kết quả trên bản thô

**Trước khi sửa code:** `Tests run: 52, Failures: 9`. Chín test CR3 đỏ, trừ
`shipMinOrderAloneIsMet` (một mã, code cũ đã đúng). Controller cũ chỉ nhận mã khi
`parts.length == 4` (`cart show`) hoặc `== 3` (`checkout`); lệnh có 2 mã bị coi là **không có mã
nào**, trả về giá gốc mà không báo lỗi.

**Trạng thái trung gian:**

| Sau bước                          | Kết quả        | Vì sao                                                                                                                                                                                                                                                     |
|-----------------------------------|----------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Migration + `OrderRepository`     | `Failures: 15` | Phía đọc đã chuyển sang `order_coupons`, phía ghi chưa ghi gì → 6 test cũ hỏng thêm (`couponOncePerCustomer`, `couponUsageLimitReached`, `discountsByCoupon`, `buy2Get1CheckoutAndReport`, `cartShowCouponAlreadyUsed`, `cartShowCouponUsageLimitReached`) |
| `OrderService` + nhánh `checkout` | `Failures: 7`  | 6 test cũ và 2 test checkout CR3 xanh lại; 7 test `cart show` CR3 còn đỏ                                                                                                                                                                                   |
| `CartService` + nhánh `cart show` | `Failures: 0`  | Xong                                                                                                                                                                                                                                                       |

**`git show --stat` của commit `1d63e3e` (`cr3: allow one money coupon and one ship coupon per order`):**

```
 src/main/java/io/github/tuantha8203/controller/ShopController.java  | 15 +++++----------
 src/main/java/io/github/tuantha8203/repository/OrderRepository.java | 21 ++++++++++++++++++---
 src/main/java/io/github/tuantha8203/service/CartService.java        | 81 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++----------------------
 src/main/java/io/github/tuantha8203/service/OrderService.java       | 84 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++---------------------
 src/main/resources/db/migration/V6__create_order_coupons.sql        | 11 +++++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                | 68 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 6 files changed, 224 insertions(+), 56 deletions(-)
```

| Chỉ số               | Giá trị                                                                                                                                                                                                                                                                                                            |
|----------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file sửa / thêm   | 6 — 4 file Java, 1 migration mới, 1 file test                                                                                                                                                                                                                                                                      |
| Số chỗ phải sửa      | 16 — migration 1; `OrderRepository` 4 (3 query + `insertCoupon`); `OrderService` 5 (import, chữ ký, khối kiểm tra và tính tiền, ghi `null` vào `coupon_code`, lưu `order_coupons`); `CartService` 3 (import, chữ ký, khối kiểm tra và tính tiền); `ShopController` 3 (import, nhánh `checkout`, nhánh `cart show`) |
| Dòng code thêm / xoá | 145 / 56 (4 file Java), cộng migration 11 dòng                                                                                                                                                                                                                                                                     |
| Bug sinh ra khi sửa  | 0 — nhưng giữa chừng có lúc 6 tính năng cũ hỏng cùng lúc                                                                                                                                                                                                                                                           |
| Rủi ro còn lại       | 5 luật áp mã giờ bị chép **4 lần** (2 khối × 2 service); cột `orders.coupon_code` thừa; checkout thêm một bước ghi mà không có transaction                                                                                                                                                                         |
| Smell                | Shotgun Surgery, Duplicated Code, Long Method, Primitive Obsession (`String[]` cho danh sách mã, `String` cho loại mã)                                                                                                                                                                                             |

Sau khi sửa: `Tests run: 52, Failures: 0, Errors: 0`.

**Ghi chú:**

- CR lớn nhất từ đầu tới giờ: 16 chỗ sửa, gấp gần 3 lần CR1. Nguyên nhân chính không phải luật
  mới khó, mà là **giả định "mỗi đơn một mã" nằm rải ở mọi tầng**: lệnh CLI, chữ ký service,
  khối tính tiền, schema, 3 câu query, báo cáo.
- Cùng một khái niệm "lượt dùng mã" mà phía đọc (3 query) và phía ghi (`checkout`) tách rời.
  Đổi một phía mà chưa đổi phía kia là 6 tính năng cũ hỏng cùng lúc.
- 5 luật áp mã giờ có 4 bản sao gần giống nhau. Thêm luật thứ 6 là phải sửa 4 nơi.
- Thứ tự áp dụng mã được biểu diễn bằng **thứ tự các dòng code**, không phải bằng dữ liệu hay một
  cấu trúc có tên. Muốn đổi thứ tự hay thêm nhóm mã thứ ba là phải viết lại cả khối.
- Lệnh có tham số thừa trước đây bị bỏ qua im lặng (2 mã bị coi là 0 mã). Đây là một dạng lỗi
  nguy hiểm: sai mà không ai biết.

## Sau refactor (điền ở giai đoạn 2)

| Chỉ số                    | Giá trị |
|---------------------------|---------|
| Số file sửa / thêm        |         |
| Số chỗ phải sửa           |         |
| Có phải sửa code cũ không |         |
| Bug / rủi ro              |         |

**Ghi chú:**