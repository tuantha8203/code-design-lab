# CR10: Nhiều phương thức giao hàng

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** Strategy, S2 (Open/Closed), Replace Conditional with Polymorphism

## Yêu cầu

Phí ship đang là 30.000đ cố định. Cửa hàng thêm giao nhanh và nhận tại cửa hàng. Mỗi phương thức tính phí một kiểu, và
mã FREESHIP xử lý khác nhau tuỳ phương thức.

### 1. Ba phương thức giao hàng

| Phương thức           | Phí ship                                                |
|-----------------------|---------------------------------------------------------|
| `STANDARD` (mặc định) | 30.000đ, như hiện tại                                   |
| `EXPRESS`             | 40.000đ + 5.000đ × **tổng số lượng** sản phẩm trong giỏ |
| `PICKUP`              | 0đ                                                      |

### 2. Lệnh chọn phương thức

| Lệnh                                  | Kết quả                             |
|---------------------------------------|-------------------------------------|
| `cart shipping <khách> <phương thức>` | `OK shipping <khách> <phương thức>` |
| Phương thức không tồn tại             | `ERROR SHIPPING_METHOD_NOT_FOUND`   |

- Khách chưa chọn thì dùng `STANDARD`.
- `cart show` và `checkout` tính phí theo phương thức đã chọn. Định dạng output giữ nguyên, chỉ con số `shipping=` thay
  đổi.
- Checkout thành công thì phương thức của khách về lại `STANDARD`, giống như giỏ được xoá.

### 3. Mã FREESHIP theo từng phương thức

| Phương thức | FREESHIP làm gì                                          |
|-------------|----------------------------------------------------------|
| `STANDARD`  | Phí ship = 0                                             |
| `EXPRESS`   | Giảm 30.000đ (bằng phí `STANDARD`), khách trả phần chênh |
| `PICKUP`    | `ERROR COUPON_NOT_APPLICABLE`                            |

`COUPON_NOT_APPLICABLE` kiểm tra **sau cùng**, sau các luật hiện có của mã ship.

### 4. Đơn nhớ phương thức giao

- Đơn lưu phương thức giao lúc checkout.
- `report export json` thêm key `"shippingMethod"` ngay sau `"shipping"`.
- `order show` và CSV giữ nguyên.

### Ví dụ

Giỏ alice: 2 × SKU1, tiền hàng 300.000đ, tổng số lượng 2.

| Phương thức | Mã   | shipping                    | total                         |
|-------------|------|-----------------------------|-------------------------------|
| `STANDARD`  | —    | 30.000                      | 330.000                       |
| `EXPRESS`   | —    | 40.000 + 5.000 × 2 = 50.000 | 350.000                       |
| `EXPRESS`   | SHIP | 50.000 − 30.000 = 20.000    | 320.000                       |
| `PICKUP`    | —    | 0                           | 300.000                       |
| `PICKUP`    | SHIP | —                           | `ERROR COUPON_NOT_APPLICABLE` |

### Test

| Test                              | Kiểm tra                                                    |
|-----------------------------------|-------------------------------------------------------------|
| `defaultIsStandard`               | Chưa chọn → `shipping=30000` như cũ                         |
| `setShippingMethod`               | `cart shipping alice EXPRESS` → `OK shipping alice EXPRESS` |
| `unknownShippingMethod`           | `cart shipping alice ROCKET` → `SHIPPING_METHOD_NOT_FOUND`  |
| `expressFee`                      | `cart show` và `checkout` cùng ra 50.000đ phí ship          |
| `expressCountsAllItems`           | Giỏ 2 SKU, tổng số lượng 3 → 55.000đ phí ship               |
| `pickupIsFree`                    | `cart show` và `checkout` cùng ra 0đ phí ship               |
| `freeshipWithExpress`             | Phí còn 20.000đ, `cart show` và `checkout` khớp nhau        |
| `freeshipWithPickupNotApplicable` | Cả `cart show` lẫn `checkout` → `COUPON_NOT_APPLICABLE`     |
| `methodResetsAfterCheckout`       | Checkout xong, giỏ mới quay về `STANDARD`                   |
| `orderRemembersMethod`            | `report export json` có `"shippingMethod":"EXPRESS"`        |
| Test JSON của CR9                 | Thêm `"shippingMethod":"STANDARD"` vào chuỗi kỳ vọng        |

## Phân tích

### Phí ship đang nằm ở đâu

`long shipping = 30000;` có **2 bản**: `CartService.showCart` và `OrderService.checkout`. Luật mã ship (`shipping = 0`)
cũng có 2 bản ở đúng 2 chỗ đó. Thêm phương thức thì mỗi bản phải biết: phương thức nào, tính phí ra sao, FREESHIP xử lý
thế nào.

### Lưu phương thức của giỏ ở đâu

| Cách                                                              | Vấn đề                                                                                                           |
|-------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------|
| Thêm cột vào `cart_items`                                         | Giỏ chưa có sản phẩm thì không có dòng nào để lưu. Mỗi dòng một bản sao, các dòng có thể lệch nhau.              |
| Biến trong bộ nhớ (`Map` trong service)                           | Giỏ nằm trong database, còn phương thức thì mất khi khởi động lại. Hai thứ thuộc cùng một giỏ mà sống ở hai nơi. |
| **Bảng riêng `cart_shipping_methods(customer, shipping_method)`** | Thêm 1 migration và 1 bảng, nhưng mỗi khách đúng 1 dòng, giỏ rỗng vẫn lưu được                                   |

Chọn bảng riêng.

### Về lại `STANDARD` sau checkout

`checkout` đã gọi `cartRepository.deleteByCustomer(customer)`. Cho hàm này xoá luôn dòng phương thức thì `checkout`
không phải sửa chỗ này. Đổi lại, tên hàm `deleteByCustomer` giờ làm nhiều hơn những gì nó nói: xoá cả sản phẩm lẫn cài
đặt của giỏ.

### Luật phí và luật FREESHIP × phương thức viết ở đâu

- **Chép vào cả `showCart` và `checkout`:** mỗi luật 2 bản, lặp lại đúng chuyện đã xảy ra với luật mã giảm ở CR1–CR3.
- **Một class `ShippingFee` chỉ có hàm `static`:** `fee(method, totalQuantity)`, `applyFreeship(method, fee)`,
  `isKnown(method)`. Hai service cùng gọi. Luật nằm 1 chỗ, nhưng bên trong vẫn là `if` theo chuỗi tên phương thức.

Chọn `ShippingFee`.

### Đơn nhớ phương thức giao

- Constructor `Order` lên **11 tham số**. 3 chỗ tạo `Order` (`checkout`, `findById`, `findAll`) phải sửa theo, giống
  CR7.
- JSON đổi định dạng (thêm key), nên mọi nơi so nguyên chuỗi JSON phải sửa: ở đây là 2 chỗ trong test CR9. Ngoài đời là
  phần mềm kế toán vừa nối ở CR9.

### Unit test CR4 bị kéo theo

`CartServicePricingTest` có class giả kế thừa `CartRepository` qua `super(null)`, chỉ viết lại `findByCustomer`. Khi
`showCart` gọi thêm `findShippingMethod`, class giả sẽ chạy hàm thật với `database = null` và ném
`NullPointerException`. Class giả phải viết lại thêm hàm này. Mỗi lần `showCart` dùng thêm một hàm của repository, class
giả lại phải theo.

### Nếu thêm `ECONOMY` tính theo cân nặng

- Sản phẩm chưa có cân nặng: phải thêm migration, sửa `Product`, `ProductRepository`, và định dạng lệnh `product add`.
- `ShippingFee.fee(method, totalQuantity)` chỉ nhận tổng số lượng. Cân nặng cần danh sách sản phẩm, nên **chữ ký hàm
  phải đổi**, và cả 2 chỗ gọi phải sửa theo.
- Thêm một nhánh `if` trong `fee`, `applyFreeship`, `isKnown`.

Mỗi phương thức cần đầu vào khác nhau, nhưng tất cả bị ép qua cùng một hàm.

## Giải pháp đề xuất

### Dữ liệu (migration `V9`)

- Bảng `cart_shipping_methods(customer TEXT PRIMARY KEY, shipping_method TEXT NOT NULL)`.
- Cột `orders.shipping_method TEXT NOT NULL DEFAULT 'STANDARD'`.

### `ShippingFee` (class mới, chỉ có hàm `static`)

- `isKnown(method)`: `STANDARD`, `EXPRESS`, `PICKUP`.
- `fee(method, totalQuantity)`: 30.000 / 40.000 + 5.000 × số lượng / 0.
- `applyFreeship(method, fee)`: `STANDARD` → 0; `EXPRESS` → `max(0, fee − 30.000)`; `PICKUP` → ném
  `COUPON_NOT_APPLICABLE`.

### `CartRepository`

- `findShippingMethod(customer)`: không có dòng thì trả `STANDARD`.
- `setShippingMethod(customer, method)`: `INSERT ... ON CONFLICT DO UPDATE`.
- `deleteByCustomer`: xoá thêm dòng trong `cart_shipping_methods`.

### `CartService`

- `setShippingMethod(customer, method)`: không `isKnown` thì ném `SHIPPING_METHOD_NOT_FOUND`.
- `showCart`: đếm `totalQuantity` trong vòng tính tiền hàng; `shipping = ShippingFee.fee(...)`; thay `shipping = 0` bằng
  `shipping = ShippingFee.applyFreeship(...)`.

### `OrderService.checkout`

Ba thay đổi giống `showCart`, cộng thêm truyền phương thức vào `new Order(...)`.

### `Order`, `OrderRepository`, `ReportService`, `ShopController`

- `Order`: field `shippingMethod`, constructor 11 tham số.
- `OrderRepository`: `insert`, `findById`, `findAll` đọc / ghi cột mới.
- `ReportService.exportJson`: thêm `"shippingMethod"` sau `"shipping"`.
- `ShopController`: nhánh `cart shipping`.

### Test cũ phải sửa

- Class giả `CartRepository` trong `CartServicePricingTest`: viết lại `findShippingMethod` trả `STANDARD`.
- Test JSON CR9: thêm `"shippingMethod":"STANDARD"`.

## Chỗ phải sửa

| File                                         | Việc                                                                   |
|----------------------------------------------|------------------------------------------------------------------------|
| `V9__add_shipping_methods.sql` (mới)         | Bảng `cart_shipping_methods`, cột `orders.shipping_method`             |
| `service/ShippingFee.java` (mới)             | Luật phí và luật FREESHIP × phương thức                                |
| `repository/CartRepository.java`             | `findShippingMethod`, `setShippingMethod`; `deleteByCustomer` xoá thêm |
| `service/CartService.java`                   | `setShippingMethod`; `showCart` tính phí theo phương thức              |
| `service/OrderService.java`                  | `checkout` tính phí theo phương thức, lưu vào đơn                      |
| `model/Order.java`                           | Field `shippingMethod`, constructor, getter / setter                   |
| `repository/OrderRepository.java`            | `insert`, `findById`, `findAll`                                        |
| `service/ReportService.java`                 | Key `shippingMethod` trong JSON                                        |
| `controller/ShopController.java`             | Nhánh `cart shipping`                                                  |
| `service/CartServicePricingTest.java` (test) | Class giả viết lại `findShippingMethod`                                |
| `MainE2ETest.java`                           | Sửa test JSON CR9; nested class `Cr10ShippingMethods` (10 test)        |

## Cái giá còn lại

- **Luật mã ship vẫn 2 bản** trong `showCart` và `checkout`. Chỉ phần tính phí được gom về `ShippingFee`, còn các kiểm
  tra hết hạn, đơn tối thiểu, đã dùng, hết lượt vẫn lặp.
- **`ShippingFee` là chuỗi `if` theo tên phương thức**, ở 3 hàm. Thêm phương thức là sửa cả 3 hàm.
- **`fee(method, totalQuantity)` chỉ đủ cho phương thức hiện có.** Phương thức cần cân nặng hay địa chỉ sẽ phải đổi chữ
  ký, kéo theo các chỗ gọi.
- **`deleteByCustomer` có tác dụng phụ ẩn**: xoá cả phương thức giao. Ai gọi hàm này để "dọn giỏ" vì lý do khác cũng sẽ
  mất phương thức.
- **Constructor `Order` 11 tham số**, toàn `long` và `String` đứng cạnh nhau.
- **Đổi JSON làm hỏng người dùng JSON**, dù chỉ thêm một key.
- **Class giả trong unit test CR4 phải theo mọi hàm mới của `CartRepository`** mà `showCart` gọi.

## Hướng lâu dài

- **Strategy:** interface `ShippingMethod` với `fee(cart)` và `applyFreeship(fee)`. Mỗi phương thức một class. `ECONOMY`
  là class mới, nhận cả giỏ nên tự lấy cân nặng, không đổi chữ ký của ai.
- **S2 (Open/Closed):** thêm phương thức không sửa `ShippingFee`, `CartService`, `OrderService`.
- **Replace Conditional with Polymorphism:** chuỗi `if (method.equals(...))` trở thành chọn object một lần, rồi gọi hàm
  của object đó.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 115, Failures: 12, Errors: 0, Skipped: 0
```

12 test đỏ: 4 test JSON của CR9 vừa đổi kỳ vọng, cộng 8 trên 10 test CR10. Hai test xanh ngay từ đầu là lưới an toàn cho
code mới:

| Test                        | Vì sao đã xanh                                                 |
|-----------------------------|----------------------------------------------------------------|
| `defaultIsStandard`         | Chưa có phương thức nào ngoài `STANDARD`, phí vẫn 30.000đ      |
| `methodResetsAfterCheckout` | Chưa có phương thức nào để nhớ, nên giỏ mới luôn là `STANDARD` |

### Sau khi sửa code

```
[INFO] Tests run: 115, Failures: 0, Errors: 0, Skipped: 0
```

Trước khi xanh có 2 lần chạy đỏ giữa chừng, xem Ghi chú.

### Thống kê commit

Commit `98910bc` (`cr10: shipping methods with per-method fees and freeship rules`). Lệnh:
`git --no-pager show --stat HEAD`

```
commit 98910bc50bd24cf0e293babc3d46870ec36884c9 (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 21:57:33 2026 +0700

    cr10: shipping methods with per-method fees and freeship rules

 src/main/java/io/github/tuantha8203/controller/ShopController.java      | 10 ++++++++++
 src/main/java/io/github/tuantha8203/model/Order.java                    | 12 +++++++++++-
 src/main/java/io/github/tuantha8203/repository/CartRepository.java      | 34 +++++++++++++++++++++++++++++++++-
 src/main/java/io/github/tuantha8203/repository/OrderRepository.java     | 17 +++++++++--------
 src/main/java/io/github/tuantha8203/service/CartService.java            | 16 ++++++++++++++--
 src/main/java/io/github/tuantha8203/service/OrderService.java           | 10 +++++++---
 src/main/java/io/github/tuantha8203/service/ReportService.java          |  2 +-
 src/main/java/io/github/tuantha8203/service/ShippingFee.java            | 37 +++++++++++++++++++++++++++++++++++++
 src/main/resources/db/migration/V9__add_shipping_methods.sql            |  8 ++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                    | 90 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++--
 src/test/java/io/github/tuantha8203/service/CartServicePricingTest.java |  7 +++++++
 11 files changed, 225 insertions(+), 18 deletions(-)
```

### Số liệu

| Chỉ số              | Giá trị                                                                                                                                                                                                                                                                                                                                                                                                                          |
|---------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file             | 11: 7 file code cũ sửa + 2 file mới (`ShippingFee`, migration `V9`) + 2 file test                                                                                                                                                                                                                                                                                                                                                |
| Số dòng             | +225 -18                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Code cũ phải sửa    | `CartRepository` +33 -1, `CartService` +14 -2, `Order` +11 -1, `ShopController` +10, `OrderRepository` +9 -8, `OrderService` +7 -3, `ReportService` +1 -1 (tổng +85 -16)                                                                                                                                                                                                                                                         |
| File mới            | `ShippingFee` +37, `V9` +8                                                                                                                                                                                                                                                                                                                                                                                                       |
| Test                | `MainE2ETest` +88 -2 (10 test mới; 2 dòng kỳ vọng JSON của CR9 phải sửa); `CartServicePricingTest` +7 (class giả phải sửa)                                                                                                                                                                                                                                                                                                       |
| Số chỗ phải sửa     | 21: `CartService` 4 (`setShippingMethod`, vòng tiền hàng, dòng phí, dòng FREESHIP), `OrderService` 4 (vòng tiền hàng, dòng phí, dòng FREESHIP, `new Order`), `CartRepository` 3 (`deleteByCustomer`, `findShippingMethod`, `setShippingMethod`), `Order` 3 (field, constructor, getter / setter), `OrderRepository` 3 (`insert`, `findById`, `findAll`), `ReportService` 1, `ShopController` 1, 2 file mới (`ShippingFee`, `V9`) |
| Số test cũ phải sửa | 5: 4 test JSON CR9 (qua 2 dòng kỳ vọng) + class giả của 9 unit test CR4 (8 test hỏng nếu không sửa)                                                                                                                                                                                                                                                                                                                              |
| Bug                 | 1 bug gõ tay lúc sửa JSON (mất key `"shipping"`), test bắt được trước khi commit                                                                                                                                                                                                                                                                                                                                                 |
| Rủi ro              | Luật mã ship vẫn 2 bản; `ShippingFee` là chuỗi `if`; `deleteByCustomer` có tác dụng phụ ẩn                                                                                                                                                                                                                                                                                                                                       |

### Ghi chú

- **Rủi ro ghi ở CR9 đã xảy ra thật.** CR9 viết: "JSON viết tay bằng `StringBuilder`... quên một dấu là JSON hỏng, và
  chỉ test so nguyên chuỗi mới phát hiện được." Ở CR10, chỉ thêm 1 key mà key bên cạnh bị mất: dòng `shipping` bị thay
  bằng dòng `shippingMethod` thay vì giữ lại. Không có lỗi biên dịch, JSON vẫn đúng cú pháp, chỉ thiếu dữ liệu. 5 test
  so nguyên chuỗi bắt được: sau khi sửa class giả CR4, lần chạy còn `Tests run: 115, Failures: 5`, đúng 5 test JSON.
  Không có các test đó thì phần mềm kế toán sẽ nhận JSON thiếu phí ship mà không ai biết.
- **Unit test CR4 là cái giá ẩn của Subclass and Override.** Sửa code xong mà chưa sửa class giả thì lần chạy ra
  `Tests run: 115, Failures: 6, Errors: 7`. Trong đó 7 Errors và 1 Failure là unit test CR4: `showCart` gọi thêm
  `findShippingMethod`, `FakeCartRepository` chưa viết lại hàm này, hàm thật chạy với `database = null` →
  `NullPointerException`. 8 trên 9 unit test hỏng với một lỗi chẳng liên quan gì tới logic tính giá mà chúng kiểm tra.
  Test còn lại không hỏng vì nó ném lỗi trước khi chạy tới dòng tính phí ship. Class giả kế thừa class thật mà chỉ viết
  lại vài hàm, nên mọi hàm mới của class thật đều là một quả mìn (Refused Bequest).
- **Gom luật phí vào `ShippingFee` giúp `showCart` và `checkout` không lệch nhau về phí.** Các test `expressFee`,
  `pickupIsFree`, `freeshipWithExpress` kiểm tra cả hai lệnh và đều xanh ngay lần đầu. Nhưng luật mã ship (hết hạn, đơn
  tối thiểu, đã dùng, hết lượt) vẫn 2 bản như CR3 (Duplicated Code).
- **`ShippingFee` có 3 hàm, mỗi hàm một chuỗi `if` theo tên phương thức.** Thêm `ECONOMY` phải sửa cả 3. Nếu `ECONOMY`
  cần cân nặng thì còn phải đổi chữ ký `fee`, kéo theo 2 chỗ gọi (Switch Statements, Shotgun Surgery).
- **Constructor `Order` lên 11 tham số.** Lần thứ hai liên tiếp (sau CR7) thêm 1 field vào `Order` kéo theo sửa 3 chỗ
  tạo `Order` (Long Parameter List).
- **`OrderService` chỉ sửa 4 dòng** nhờ `ShippingFee` và nhờ `deleteByCustomer` tự xoá phương thức. Đổi lại,
  `deleteByCustomer` làm một việc mà tên hàm không nói ra.

## Sau refactor

Làm lại ở plan P7. Nhánh này chưa có `report export json` (CR9), nên không có phần JSON. Số liệu tính sau bước dọn đường:
`Order` giữ một `PriceBreakdown`, và phí 30.000đ đã nằm trong `StandardShipping`.

| Chỉ số                                                       | Bản thô                                                       | Sau refactor                                                                 |
|--------------------------------------------------------------|---------------------------------------------------------------|------------------------------------------------------------------------------|
| Số file                                                      | 11                                                            | 18: 8 code cũ + 3 class mới + 1 migration + 6 test                           |
| Dòng đổi trong code cũ                                       | +85 -16                                                       | +75 -16                                                                      |
| Số đoạn code bị đổi (`git diff -U0`, trừ test)               | 31                                                            | 27                                                                           |
| Số test cũ phải sửa                                          | 5 (4 test JSON + class giả CR4)                               | 0 test; 2 class giả và 1 builder phải theo, compiler nhắc                    |
| Luật phí ship nằm ở mấy chỗ                                  | 1 (`ShippingFee`), nhưng 3 hàm cùng `if` theo tên phương thức | Mỗi cách giao một class; không còn `if` theo tên                             |
| Thêm phương thức không cần dữ liệu mới                       | Sửa 3 hàm của `ShippingFee`                                   | 1 class mới + 1 phần tử trong `ShippingMethods`                              |
| Thêm phương thức `ECONOMY` (theo cân nặng) tốn bao nhiêu chỗ | Migration, `Product`, repository, lệnh; đổi chữ ký `fee` và 2 chỗ gọi; 3 nhánh `if` | Như trên, nhưng vẫn cần migration, `Product`, repository, lệnh, và thêm cân nặng vào `OrderLine` |
| Bug / rủi ro                                                 | 1 bug gõ tay; 8 unit test CR4 hỏng nếu quên class giả         | 0 bug                                                                        |

`deleteByCustomer` đổi tên thành `clear`, vì giờ nó xóa cả sản phẩm lẫn cách giao đã chọn. Bản thô giữ tên cũ nên có tác dụng
phụ ẩn.

Key `"shippingMethod"` trong JSON được làm bù ở plan P13, sau khi có `report export json` (P12).
