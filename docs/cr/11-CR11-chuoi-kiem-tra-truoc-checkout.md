# CR11: Chuỗi kiểm tra trước checkout

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** Chain of Responsibility, S2 (Open/Closed), Introduce Parameter Object

## Yêu cầu

Bộ phận chống gian lận và chăm sóc khách hàng đưa ra 4 luật mới. Đơn phải qua các luật này **trước khi trừ tiền**, chen
vào đúng vị trí giữa các kiểm tra `checkout` đang có.

### 1. Bốn luật mới

| Luật                                                                                                   | Lệnh điều khiển                                                                                                                  | Lỗi khi vi phạm                 |
|--------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------|---------------------------------|
| **Bảo trì:** đang bảo trì thì không ai checkout được                                                   | `shop maintenance on` / `off` → `OK maintenance on` / `OK maintenance off`                                                       | `ERROR SHOP_CLOSED`             |
| **Khách bị khoá**                                                                                      | `customer block <khách>` → `OK customer <khách> blocked`; `customer unblock <khách>` → `OK customer <khách> unblocked`           | `ERROR CUSTOMER_BLOCKED`        |
| **Giới hạn số lượng:** mỗi SKU có thể giới hạn số lượng tối đa trong một đơn                           | `product limit <sku> <n>` → `OK product <sku> limit <n>`. `n = 0` là bỏ giới hạn. SKU không tồn tại → `ERROR PRODUCT_NOT_FOUND`. | `ERROR QUANTITY_LIMIT_EXCEEDED` |
| **Đơn đầu tiên:** khách chưa có đơn nào (không tính đơn đã huỷ) thì `total` không được vượt 3.000.000đ | —                                                                                                                                | `ERROR FIRST_ORDER_LIMIT`       |

- Mặc định: không bảo trì, không khoá, không giới hạn.
- Khoá được cả khách chưa từng mua. Khoá không làm mất điểm thưởng.
- Trạng thái khoá và giới hạn số lượng phải còn sau khi khởi động lại. Trạng thái bảo trì thì không cần.

### 2. Thứ tự kiểm tra trong `checkout`

| # | Kiểm tra                               | Lỗi                       | Mới / cũ |
|---|----------------------------------------|---------------------------|----------|
| 1 | Bảo trì                                | `SHOP_CLOSED`             | **Mới**  |
| 2 | Giỏ rỗng                               | `CART_EMPTY`              | Cũ       |
| 3 | Khách bị khoá                          | `CUSTOMER_BLOCKED`        | **Mới**  |
| 4 | Giới hạn số lượng từng SKU (cả giỏ)    | `QUANTITY_LIMIT_EXCEEDED` | **Mới**  |
| 5 | Hết hàng                               | `OUT_OF_STOCK`            | Cũ       |
| 6 | Các luật mã giảm giá, phương thức giao | `COUPON_...`              | Cũ       |
| 7 | Đơn đầu tiên quá 3.000.000đ            | `FIRST_ORDER_LIMIT`       | **Mới**  |
| 8 | Thanh toán                             | `PAYMENT_FAILED`          | Cũ       |

- Vi phạm bất kỳ luật nào thì không gọi cổng thanh toán (`log show` không có dòng `PAY`), không tạo đơn, giỏ giữ nguyên.
- `cart show` **không** chạy 4 luật mới. Đây là lệnh xem giá, không phải lệnh đặt hàng.

### Ví dụ

| Tình huống                                                                        | `checkout alice`                                 |
|-----------------------------------------------------------------------------------|--------------------------------------------------|
| `shop maintenance on`                                                             | `ERROR SHOP_CLOSED` (`cart show alice` vẫn chạy) |
| `customer block alice`                                                            | `ERROR CUSTOMER_BLOCKED`                         |
| `customer block alice` rồi `customer unblock alice`                               | `OK order 1 ...`                                 |
| `product limit SKU1 2`, giỏ có 3 × SKU1                                           | `ERROR QUANTITY_LIMIT_EXCEEDED`                  |
| Sản phẩm `TV` giá 1.000.000đ, alice mua 4 cái (total 4.030.000đ), chưa có đơn nào | `ERROR FIRST_ORDER_LIMIT`                        |
| alice đã có 1 đơn `PAID`, rồi mua 4 × `TV`                                        | `OK order 2 total=4030000`                       |
| Đơn đầu của alice đã huỷ, rồi mua 4 × `TV`                                        | `ERROR FIRST_ORDER_LIMIT`                        |
| Bảo trì **và** giỏ rỗng                                                           | `ERROR SHOP_CLOSED`                              |
| Bị khoá **và** giỏ rỗng                                                           | `ERROR CART_EMPTY`                               |

### Test

| Test                            | Kiểm tra                                                                       |
|---------------------------------|--------------------------------------------------------------------------------|
| `maintenanceBlocksCheckout`     | Bảo trì → `SHOP_CLOSED`; `cart show` vẫn ra giá                                |
| `maintenanceOffAllowsCheckout`  | Bật rồi tắt bảo trì → checkout được                                            |
| `blockedCustomerCannotCheckout` | Khoá → `CUSTOMER_BLOCKED`; mở khoá → checkout được                             |
| `blockCustomerWhoNeverBought`   | Khoá khách chưa có dòng trong `customers` vẫn có tác dụng                      |
| `blockedCustomerKeepsPoints`    | Khoá không làm mất điểm thưởng đã có                                           |
| `quantityLimitExceeded`         | Giới hạn 2, mua 3 → `QUANTITY_LIMIT_EXCEEDED`; mua đúng 2 → được               |
| `quantityLimitZeroMeansNone`    | Đặt giới hạn rồi đặt về 0 → mua được                                           |
| `quantityLimitUnknownProduct`   | `product limit NOPE 2` → `PRODUCT_NOT_FOUND`                                   |
| `quantityLimitSeenThroughCache` | Đọc sản phẩm (vào cache) rồi mới đặt giới hạn → checkout vẫn thấy giới hạn mới |
| `firstOrderLimit`               | Đơn đầu 4.030.000đ → `FIRST_ORDER_LIMIT`                                       |
| `firstOrderExactlyAtLimit`      | Đơn đầu đúng 3.000.000đ (PICKUP) → được                                        |
| `secondOrderHasNoLimit`         | Đã có 1 đơn → đơn lớn đi qua                                                   |
| `cancelledOrderDoesNotCount`    | Đơn đầu đã huỷ → đơn lớn vẫn bị chặn                                           |
| `checkOrderMaintenanceFirst`    | Bảo trì + giỏ rỗng → `SHOP_CLOSED`                                             |
| `checkOrderEmptyBeforeBlocked`  | Bị khoá + giỏ rỗng → `CART_EMPTY`                                              |
| `failedCheckDoesNotCallPayment` | Bị chặn ở luật mới → `log show` không có dòng `PAY`                            |

## Phân tích

### `checkout` đang kiểm tra những gì

Theo thứ tự: giỏ rỗng → hết hàng (trong vòng tính tiền hàng) → tìm mã, tổ hợp mã → luật mã giảm tiền → luật mã ship và
phương thức giao → thanh toán. Tất cả nằm liền trong một hàm, mỗi kiểm tra là một `if ... throw`.

### Mỗi luật cần dữ liệu khác nhau

| Luật              | Cần                                 | Có sẵn lúc nào        |
|-------------------|-------------------------------------|-----------------------|
| Bảo trì           | Cờ của cửa hàng                     | Ngay đầu hàm          |
| Khách bị khoá     | Tên khách, bảng `customers`         | Ngay đầu hàm          |
| Giới hạn số lượng | Giỏ, giới hạn của từng sản phẩm     | Sau khi đọc giỏ       |
| Đơn đầu tiên      | Tên khách, số đơn chưa huỷ, `total` | Sau khi tính xong giá |

Vì đầu vào khác nhau, các luật không gom được vào một vòng lặp "chạy lần lượt". Mỗi luật phải được gọi tay ở đúng chỗ,
với đúng tham số.

### Lưu trạng thái ở đâu

| Trạng thái        | Chỗ lưu                      | Lý do                                                          |
|-------------------|------------------------------|----------------------------------------------------------------|
| Khách bị khoá     | Cột `customers.blocked`      | Phải còn sau khi khởi động lại. Bảng `customers` đã có từ CR6. |
| Giới hạn số lượng | Cột `products.max_per_order` | Phải còn sau khi khởi động lại. Là thuộc tính của sản phẩm.    |
| Bảo trì           | Field trong `OrderService`   | Không cần giữ khi khởi động lại; hiện chỉ `checkout` cần biết  |

### Khoá khách chưa có dòng trong `customers`

Bảng `customers` chỉ có dòng khi khách được cộng điểm lần đầu. Khoá dùng
`INSERT ... ON CONFLICT DO UPDATE SET blocked = ...`, nên khách chưa có dòng thì tạo mới với 0 điểm, khách đã có thì giữ
nguyên điểm.

### Giới hạn số lượng và cache (CR8)

`ProductRepository` cache sản phẩm, và chỉ đúng khi **mọi hàm ghi** đều xoá cache. Hàm ghi thứ tư `updateMaxPerOrder`
cũng phải xoá. Quên thì `checkout` đọc sản phẩm cũ trong cache với giới hạn 0, và luật mới lặng lẽ không có tác dụng.
Test `quantityLimitSeenThroughCache` canh đúng chỗ này.

### `Product` thêm field

Constructor `Product(sku, name, price, stock)` đang được dùng ở `ProductService.addProduct`,
`ProductRepository.findBySku`, và trong class giả của unit test CR4. Đổi sang 5 tham số thì cả 3 chỗ phải sửa. Giữ
constructor 4 tham số, thêm field `maxPerOrder` có getter / setter, `findBySku` gán qua setter. Không chỗ nào khác phải
sửa, nhưng object `Product` tạo bằng constructor sẽ ngầm có `maxPerOrder = 0`.

### "Đơn đầu tiên" đếm thế nào

Thêm `OrderRepository.countActiveByCustomer`: đếm đơn của khách **có `status <> 'CANCELLED'`**. Đây là truy vấn thứ sáu
phải tự nhớ lọc đơn huỷ (CR7 có 5).

### `cart show` không chạy luật mới

Ở CR1, `cart show` và `checkout` tính **giá** khác nhau cho cùng một giỏ. Đó là bug, vì cả hai cùng trả lời câu hỏi "giỏ
này bao nhiêu tiền". Ở CR11 là **chủ ý**: `cart show` trả lời "bao nhiêu tiền", còn `checkout` trả lời thêm "có được đặt
không". Khách có thể thấy giá rồi bị chặn lúc đặt. Nếu sau này muốn `cart show` cảnh báo trước, thì 4 luật sẽ phải có
bản thứ hai.

## Giải pháp đề xuất

### Migration `V10`

- `customers.blocked BOOLEAN NOT NULL DEFAULT FALSE`
- `products.max_per_order INT NOT NULL DEFAULT 0`

### `CustomerRepository`, `CustomerService`

- `setBlocked(name, blocked)`: upsert, giữ nguyên điểm.
- `isBlocked(name)`: không có dòng thì `false`.
- `CustomerService.block(name)`, `unblock(name)`.

### `Product`, `ProductRepository`, `ProductService`

- `Product`: field `maxPerOrder` + getter / setter, giữ constructor cũ.
- `ProductRepository.findBySku`: đọc thêm `max_per_order`.
- `ProductRepository.updateMaxPerOrder(sku, n)`: `UPDATE`, xong thì xoá cache.
- `ProductService.setLimit(sku, n)`: SKU không tồn tại thì ném `PRODUCT_NOT_FOUND`.

### `OrderRepository`

`countActiveByCustomer(customer)`: đếm đơn chưa huỷ.

### `OrderService`

- Field `maintenance` + `setMaintenance(boolean)`.
- 4 hàm private: `checkShopOpen()`, `checkNotBlocked(customer)`, `checkQuantityLimits(items)`,
  `checkFirstOrderLimit(customer, total)`.
- Gọi trong `checkout` đúng thứ tự: `checkShopOpen` trước khi đọc giỏ; `checkNotBlocked` và `checkQuantityLimits` sau
  khi kiểm tra giỏ rỗng, trước vòng hết hàng; `checkFirstOrderLimit` sau khi tính `total`, trước thanh toán.

### `ShopController`

Nhánh `shop maintenance`, `customer block`, `customer unblock`, `product limit`.

## Chỗ phải sửa

| File                                           | Việc                                                          |
|------------------------------------------------|---------------------------------------------------------------|
| `V10__add_blocked_and_product_limit.sql` (mới) | Cột `customers.blocked`, `products.max_per_order`             |
| `model/Product.java`                           | Field `maxPerOrder`, getter / setter                          |
| `repository/ProductRepository.java`            | `findBySku` đọc cột mới; thêm `updateMaxPerOrder` (xoá cache) |
| `service/ProductService.java`                  | `setLimit`                                                    |
| `repository/CustomerRepository.java`           | `setBlocked`, `isBlocked`                                     |
| `service/CustomerService.java`                 | `block`, `unblock`                                            |
| `repository/OrderRepository.java`              | `countActiveByCustomer`                                       |
| `service/OrderService.java`                    | Cờ bảo trì; 4 hàm kiểm tra; gọi trong `checkout`              |
| `controller/ShopController.java`               | 4 nhánh lệnh                                                  |
| `MainE2ETest.java`                             | Nested class `Cr11CheckoutRules` (16 test)                    |

## Cái giá còn lại

- **Thứ tự 8 bước kiểm tra nằm cứng trong thân `checkout`.** Muốn đổi thứ tự, thêm hay bỏ một luật đều phải sửa
  `checkout`, hàm vốn đã dài nhất dự án.
- **Mỗi luật một chữ ký khác nhau** (`()`, `(customer)`, `(items)`, `(customer, total)`). Không có cách nào duyệt "tất
  cả luật" bằng một vòng lặp.
- **Cờ bảo trì nằm trong `OrderService`.** Đây là trạng thái của cả cửa hàng, nhưng chỉ `checkout` biết. Sau này huỷ đơn
  hay thêm giỏ cũng cần chặn khi bảo trì thì cờ phải chuyển đi chỗ khác.
- **`Product` có field mà constructor không nhận.** Object tạo bằng constructor ngầm có `maxPerOrder = 0`, dễ quên.
- **`Customer` không có field `blocked`** dù bảng có cột này. Model và bảng lệch nhau.
- **Truy vấn thứ sáu tự nhớ lọc đơn huỷ.**
- **Hàm ghi thứ tư của `ProductRepository` tự nhớ xoá cache.**
- **Thêm luật thứ năm** ("tối đa 3 đơn một ngày"): thêm truy vấn đếm, thêm hàm private, chèn lời gọi vào `checkout`,
  thêm lệnh điều khiển nếu có.

## Hướng lâu dài

- **Chain of Responsibility:** interface `CheckoutRule` với một hàm `check(context)`. Danh sách luật theo thứ tự được
  dựng ở một chỗ. `checkout` chỉ duyệt danh sách.
- **Introduce Parameter Object:** `CheckoutContext` chứa khách, giỏ, giá đã tính. Mọi luật nhận cùng một kiểu, nên duyệt
  được bằng vòng lặp.
- **S2 (Open/Closed):** thêm luật là thêm một class và một dòng trong danh sách, không sửa `checkout`.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 131, Failures: 11, Errors: 0, Skipped: 0
```

11 trên 16 test CR11 đỏ. 5 test **xanh ngay từ đầu**, vì chúng kiểm tra những trường hợp luật mới **không được chặn**.
Chúng là lưới an toàn:

| Test                           | Vì sao đã xanh                                  |
|--------------------------------|-------------------------------------------------|
| `blockedCustomerKeepsPoints`   | Chưa có lệnh khoá, nên điểm không đổi           |
| `quantityLimitZeroMeansNone`   | Chưa có giới hạn, nên mua 3 cái được            |
| `firstOrderExactlyAtLimit`     | Chưa có luật đơn đầu, nên đơn 3.000.000đ đi qua |
| `secondOrderHasNoLimit`        | Như trên                                        |
| `checkOrderEmptyBeforeBlocked` | Giỏ rỗng vẫn báo `CART_EMPTY` như cũ            |

### Sau khi sửa code

```
[INFO] Tests run: 131, Failures: 0, Errors: 0, Skipped: 0
```

### Thống kê commit

Commit `a29b9a5` (`cr11: pre-checkout rules for maintenance, blocked customers, quantity and first-order limits`). Lệnh:
`git --no-pager show --stat HEAD`

```
commit a29b9a5de1f48ff866bffb9fc3d658a0532639ce (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 22:11:45 2026 +0700

    cr11: pre-checkout rules for maintenance, blocked customers, quantity and first-order limits

 src/main/java/io/github/tuantha8203/controller/ShopController.java     |  23 +++++++++++++++
 src/main/java/io/github/tuantha8203/model/Product.java                 |   9 ++++++
 src/main/java/io/github/tuantha8203/repository/CustomerRepository.java |  28 ++++++++++++++++++
 src/main/java/io/github/tuantha8203/repository/OrderRepository.java    |  14 +++++++++
 src/main/java/io/github/tuantha8203/repository/ProductRepository.java  |  17 ++++++++++-
 src/main/java/io/github/tuantha8203/service/CustomerService.java       |  10 +++++++
 src/main/java/io/github/tuantha8203/service/OrderService.java          |  49 +++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/ProductService.java        |   8 ++++++
 src/main/resources/db/migration/V10__add_blocked_and_product_limit.sql |   5 ++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                   | 222 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++---------------------------------------
 10 files changed, 323 insertions(+), 62 deletions(-)
```

Thanh `+++---` ở trên bị thu nhỏ theo độ rộng terminal. Số chính xác từng file lấy từ
`git --no-pager show --numstat HEAD`:

```
23      0       src/main/java/io/github/tuantha8203/controller/ShopController.java
9       0       src/main/java/io/github/tuantha8203/model/Product.java
28      0       src/main/java/io/github/tuantha8203/repository/CustomerRepository.java
14      0       src/main/java/io/github/tuantha8203/repository/OrderRepository.java
16      1       src/main/java/io/github/tuantha8203/repository/ProductRepository.java
10      0       src/main/java/io/github/tuantha8203/service/CustomerService.java
49      0       src/main/java/io/github/tuantha8203/service/OrderService.java
8       0       src/main/java/io/github/tuantha8203/service/ProductService.java
5       0       src/main/resources/db/migration/V10__add_blocked_and_product_limit.sql
161     61      src/test/java/io/github/tuantha8203/MainE2ETest.java
```

### Số liệu

| Chỉ số                 | Giá trị                                                                                                                                                                                                                                                                                                                                 |
|------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                | 10: 8 file code cũ sửa + 1 migration + 1 test                                                                                                                                                                                                                                                                                           |
| Số dòng                | +323 -62                                                                                                                                                                                                                                                                                                                                |
| Code cũ phải sửa       | `OrderService` +49, `CustomerRepository` +28, `ShopController` +23, `ProductRepository` +16 -1, `OrderRepository` +14, `CustomerService` +10, `Product` +9, `ProductService` +8 (tổng +157 -1)                                                                                                                                          |
| File mới               | `V10` +5                                                                                                                                                                                                                                                                                                                                |
| Test                   | +161 -61 (16 test mới). 61 dòng xoá là các lời gọi `String.join(...)` nhiều dòng trong test CR8 được định dạng lại; nội dung test không đổi.                                                                                                                                                                                            |
| Số chỗ phải sửa        | 24: `OrderService` 9 (hằng số + cờ bảo trì, `setMaintenance`, 3 chỗ gọi trong `checkout`, 4 hàm kiểm tra), `ShopController` 4, `ProductRepository` 2 (`findBySku`, `updateMaxPerOrder`), `Product` 2 (field, getter / setter), `CustomerRepository` 2, `CustomerService` 2, `ProductService` 1, `OrderRepository` 1, 1 file mới (`V10`) |
| Số dòng của `checkout` | 142 → 151                                                                                                                                                                                                                                                                                                                               |
| Bug                    | 0                                                                                                                                                                                                                                                                                                                                       |
| Rủi ro                 | Thứ tự luật cứng trong `checkout`; cờ bảo trì nằm trong `OrderService`; truy vấn thứ sáu tự nhớ lọc đơn huỷ                                                                                                                                                                                                                             |

### Ghi chú

- **`checkout` chỉ dài thêm 9 dòng (142 → 151)** nhờ tách mỗi luật thành một hàm private. Nhưng thân `checkout` giờ có
  **3 chỗ gọi luật nằm rải ở đầu, giữa và cuối hàm**, xen giữa các kiểm tra cũ viết thẳng (`CART_EMPTY`, `OUT_OF_STOCK`,
  các luật mã). Đọc `checkout` thì không thấy được danh sách "các luật trước khi trừ tiền" ở một chỗ (Long Method).
- **Mỗi luật một chữ ký khác nhau**, vì mỗi luật cần dữ liệu có sẵn ở thời điểm khác nhau. Đây là lý do 4 hàm không gom
  được vào một danh sách, và thứ tự phải viết cứng bằng vị trí của lời gọi.
- **`OrderService` không phải đổi constructor**, vì `customerRepository` (CR6) và `productRepository` đã có sẵn. Đổi
  lại, `OrderService` giờ thay đổi vì thêm một lý do nữa (luật chống gian lận), sau mã giảm giá, thanh toán, thông báo,
  điểm thưởng, huỷ đơn, phương thức giao (Divergent Change).
- **8 file code cũ phải sửa cho 4 luật**, mỗi luật kéo theo repository + service + controller + đôi khi model và
  migration (Shotgun Surgery).
- **Hai "luật phải tự nhớ" từ các CR trước lại xuất hiện:** truy vấn thứ sáu lọc `status <> 'CANCELLED'` (CR7), và hàm
  ghi thứ tư của `ProductRepository` xoá cache (CR8). Test `quantityLimitSeenThroughCache` và
  `cancelledOrderDoesNotCount` canh hai chỗ này (Duplicated Code).
- **Cache của CR8 làm luật giới hạn số lượng "miễn phí":** `checkQuantityLimits` đọc lại mọi sản phẩm trong giỏ nhưng
  không tốn thêm truy vấn database.

## Sau refactor

Làm lại ở plan P9. Nhánh này chưa có CR6, CR7, CR8, CR10, nên bỏ 3 test (điểm thưởng, hủy đơn, cache), viết lại 2 test, thêm 3
test mới (2 cho thứ tự luật, 1 cho giới hạn số âm). Số liệu dưới đây tính sau khi đã chuyển hai kiểm tra có sẵn thành luật.

| Chỉ số                              | Bản thô                                                      | Sau refactor                                                          |
|-------------------------------------|--------------------------------------------------------------|-----------------------------------------------------------------------|
| Số file                             | 10: 8 code cũ + 1 migration + 1 test                         | 21: 8 code cũ + 9 file code mới + 1 migration + 3 test                |
| Số dòng                             | +323 -62 (code cũ +157 -1)                                   | +475 -11 (code cũ +90 -9)                                             |
| Dòng phải sửa trong `OrderService`  | +49                                                          | 0                                                                     |
| Số dòng của `checkout`              | 142 → 151                                                    | 43 → 40, do bước chuyển hai kiểm tra cũ; CR11 không thêm dòng nào      |
| Thứ tự các luật nằm ở đâu           | Cứng trong thân `checkout`, 3 vị trí gọi xen với kiểm tra cũ | Danh sách trong `Main`, trừ luật mã giảm giá nằm giữa hai chuỗi       |
| Thêm luật thứ năm tốn bao nhiêu chỗ | Truy vấn mới + hàm private + chèn lời gọi vào `checkout`     | 1 class luật + 1 dòng trong `Main`, cộng truy vấn và lệnh nếu cần     |
| Bug / rủi ro                        | 0 bug; thứ tự luật cứng; cờ bảo trì nằm sai chỗ              | 0 bug; hai luật cùng đọc sản phẩm nên thừa truy vấn                   |

Số file tăng gấp đôi. Phần lớn là việc không pattern nào bỏ được: bảng mới, truy vấn mới, lệnh mới. Cái khác là `checkout`
không phải biết về bốn luật.

Bảng `customers` ở đây chỉ có tên và cờ khóa, do migration `V7` tạo. Nó trùng số với `V7` của `naive-cr` nhưng khác nội dung.
