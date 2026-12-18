# CR8: Log, retry và cache

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** Decorator, Proxy, S1 (Single Responsibility)

## Yêu cầu

Đội vận hành cần ba thứ:

- **Log:** biết mỗi lần gọi ra ngoài (cổng thanh toán, email, SMS) đã xảy ra gì.
- **Retry:** cổng thanh toán và cổng SMS hay lỗi chập chờn, lỗi tạm thời thì phải thử lại.
- **Cache:** bớt số lần đọc bảng `products`, vì cùng một sản phẩm đang bị đọc nhiều lần trong một thao tác.

### 1. Log mọi lần gọi ra ngoài

Mỗi lần gọi ra ngoài thì ghi 1 dòng. Có retry thì mỗi lần thử 1 dòng.

| Kênh     | Khi nào                  | Mẫu dòng log                                |
|----------|--------------------------|---------------------------------------------|
| `PAY`    | Thu tiền                 | `PAY fakepay amount=330000 attempt=1 OK`    |
| `REFUND` | Hoàn tiền                | `REFUND fakepay amount=330000 attempt=1 OK` |
| `EMAIL`  | Gửi email xác nhận / huỷ | `EMAIL confirm alice order=1 attempt=1 OK`  |
| `SMS`    | Gửi SMS xác nhận / huỷ   | `SMS cancel alice order=1 attempt=2 DOWN`   |

| Kết quả    | Nghĩa        | Thử lại?  |
|------------|--------------|-----------|
| `OK`       | Thành công   | Không cần |
| `DECLINED` | Bị từ chối   | Không     |
| `DOWN`     | Lỗi tạm thời | Có        |

- QuickPay: sandbox code `0` → `OK`, `51` → `DECLINED`, `91` → `DOWN`.
- Đơn 0đ không gọi cổng, nên không có dòng `PAY` / `REFUND`. Đơn QuickPay bị từ chối huỷ (`REFUND_NOT_SUPPORTED`) cũng
  không gọi cổng, nên không có dòng `REFUND`.
- `log show` trả về tất cả dòng log theo thứ tự, nối bằng `\n`. Chưa có dòng nào thì trả về chuỗi rỗng.
- Dòng `[LOG] ...` trên `System.err` của CR6 / CR7 giữ nguyên.

### 2. Retry khi lỗi tạm thời

- `DOWN` thì thử lại, **tối đa 3 lần, tính cả lần đầu**. `DECLINED` thì dừng ngay.
- Áp dụng cho `PAY`, `REFUND`, `SMS`. `EMAIL` không có chế độ lỗi nên chỉ log, luôn `attempt=1`.
- Hết 3 lần vẫn `DOWN`:
    - `PAY` → `ERROR PAYMENT_FAILED`, không lưu đơn, giỏ giữ nguyên.
    - `REFUND` → `ERROR REFUND_FAILED`, không thay đổi gì.
    - `SMS` → ghi `[LOG]` như CR6, đơn vẫn thành công.
- Không chờ giữa các lần thử.

| Lệnh                   | Kết quả               | Nghĩa                                                                                                                       |
|------------------------|-----------------------|-----------------------------------------------------------------------------------------------------------------------------|
| `payment set ok`       | `OK payment ok`       | Luôn `OK`                                                                                                                   |
| `payment set fail`     | `OK payment fail`     | Luôn `DECLINED`                                                                                                             |
| `payment set random`   | `OK payment random`   | `OK` hoặc `DECLINED` ngẫu nhiên                                                                                             |
| `payment set down <n>` | `OK payment down <n>` | `n` lần gọi cổng tiếp theo `DOWN`, sau đó về `ok`. Dùng chung cho FakePay và QuickPay (code `91`), cho cả thu và hoàn tiền. |
| `sms set ok`           | `OK sms ok`           | Luôn `OK`                                                                                                                   |
| `sms set fail`         | `OK sms fail`         | Luôn `DOWN` (cổng SMS sập hẳn)                                                                                              |
| `sms set down <n>`     | `OK sms down <n>`     | `n` lần gửi tiếp theo `DOWN`, sau đó về `ok`                                                                                |

### 3. Cache sản phẩm

- Mỗi SKU chỉ được đọc từ bảng `products` **tối đa 1 lần**, cho tới khi sản phẩm đó thay đổi.
- Sản phẩm thay đổi khi: thêm sản phẩm, trừ kho, cộng kho. Sau khi thay đổi, lần đọc tiếp theo **phải thấy dữ liệu
  mới**.
- Chỉ cache sản phẩm **tìm thấy**. SKU không tồn tại thì lần nào cũng đọc lại.
- `stats product-queries` → `product-queries <n>`, với `n` là số câu `SELECT` thật sự chạy vào bảng `products`.
  `stats reset` → `OK stats reset`, đưa bộ đếm về 0.

### Ví dụ

| Tình huống                                | Kết quả                                | `log show`                                                                                                                     |
|-------------------------------------------|----------------------------------------|--------------------------------------------------------------------------------------------------------------------------------|
| alice checkout 2 × SKU1                   | `OK order 1 total=330000`              | `PAY fakepay amount=330000 attempt=1 OK`, `EMAIL confirm alice order=1 attempt=1 OK`, `SMS confirm alice order=1 attempt=1 OK` |
| `payment set down 2`, checkout            | `OK order 1 total=330000`              | `PAY ... attempt=1 DOWN`, `attempt=2 DOWN`, `attempt=3 OK`, `EMAIL ...`, `SMS ...`                                             |
| `payment set down 3`, checkout            | `ERROR PAYMENT_FAILED`, giỏ còn nguyên | 3 dòng `PAY ... DOWN`                                                                                                          |
| `payment set fail`, checkout              | `ERROR PAYMENT_FAILED`                 | `PAY fakepay amount=330000 attempt=1 DECLINED`                                                                                 |
| `sms set down 5`, checkout                | `OK order 1 ...`                       | `PAY ... OK`, `EMAIL ... OK`, 3 dòng `SMS ... DOWN`                                                                            |
| `cart add` 2 SKU, `cart show`, `checkout` | —                                      | `product-queries 2` (trước CR8: 8)                                                                                             |

### Test

| Test                       | Kiểm tra                                                                               |
|----------------------------|----------------------------------------------------------------------------------------|
| `logEmptyAtStart`          | `log show` → chuỗi rỗng                                                                |
| `logCheckout`              | 3 dòng `PAY`, `EMAIL confirm`, `SMS confirm` đúng thứ tự                               |
| `logCancel`                | Sau 3 dòng checkout là 3 dòng `REFUND`, `EMAIL cancel`, `SMS cancel`                   |
| `payRetrySucceeds`         | `payment set down 2` → đơn thành công, 3 dòng `PAY`                                    |
| `payRetryGivesUp`          | `payment set down 3` → `PAYMENT_FAILED`, giỏ còn, không có đơn                         |
| `payDeclinedNoRetry`       | `payment set fail` → 1 dòng `DECLINED`                                                 |
| `refundRetrySucceeds`      | `payment set down 1` → huỷ thành công, 2 dòng `REFUND`                                 |
| `smsRetryGivesUp`          | `sms set down 5` → đơn vẫn OK, 3 dòng `SMS ... DOWN`                                   |
| `quickPayRetry`            | QuickPay + `payment set down 1` → 2 dòng `PAY quickpay`                                |
| `productShowReadsOnce`     | 3 lần `product show SKU1` → `product-queries 1`                                        |
| `checkoutReadsEachSkuOnce` | `cart add` 2 SKU + `cart show` + `checkout` → `product-queries 2`                      |
| `cacheSeesStockChange`     | Sau checkout và sau huỷ, `product show` thấy kho mới                                   |
| `cacheSeesNewProduct`      | `product show NEW` báo không có → `product add NEW` → `product show NEW` thấy sản phẩm |

## Phân tích

### Có bao nhiêu chỗ gọi ra ngoài

| Chỗ gọi                     | Ở đâu                   |
|-----------------------------|-------------------------|
| Thu tiền FakePay / QuickPay | `PaymentService.pay`    |
| Hoàn tiền FakePay           | `PaymentService.refund` |
| Email xác nhận / huỷ        | `EmailService`, 2 hàm   |
| SMS xác nhận / huỷ          | `SmsService`, 2 hàm     |

Những hàm này được gọi từ `OrderService.checkout` và `OrderService.cancelOrder`.

### Đặt log và retry ở đâu

| Cách                                     | Ưu                                                                                                 | Nhược                                                                                                                           |
|------------------------------------------|----------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------|
| Trong `OrderService`, quanh từng lời gọi | Thấy hết luồng ở một chỗ                                                                           | `checkout` và `cancelOrder` vốn đã dài, giờ thêm 6 vòng lặp retry và 6 chỗ ghi log. `OrderService` có thêm 2 lý do để thay đổi. |
| **Trong từng service gọi ra ngoài**      | `OrderService`, `CartService` không phải sửa. Retry nằm sát chỗ biết lỗi là `DOWN` hay `DECLINED`. | Mỗi service tự viết vòng lặp retry và tự định dạng dòng log của mình                                                            |

Chọn đặt trong từng service.

### `pay()` chỉ trả `boolean`

`DECLINED` và `DOWN` cần xử lý khác nhau, nhưng `pay()` chỉ nói được đúng / sai. Nếu đổi kiểu trả về thì `OrderService`
phải sửa theo. Nếu để vòng retry **bên trong** `PaymentService`, thì bên trong dùng 3 trạng thái, bên ngoài vẫn trả
`boolean` như cũ, `OrderService` không đổi.

### Thử lại thanh toán có nguy hiểm

`DOWN` có thể là "cổng đã trừ tiền nhưng câu trả lời bị mất trên đường về". Nếu lần thử sau lại trừ tiền thì khách bị
trừ hai lần. Cổng thật xử lý bằng **mã tham chiếu cố định** cho cả các lần thử: cổng thấy cùng mã thì không trừ lại.
Trước CR8, `PaymentService` sinh `orderRef` mới cho mỗi lần gọi `charge`. Giải pháp sinh **một lần cho mỗi lần `pay`**
rồi dùng lại cho cả các lần thử.

### Ai giữ danh sách log

- **Biến `static`:** mọi chỗ đều gọi được, không cần truyền. Nhưng mỗi test tạo `Main` mới mà danh sách log vẫn còn dòng
  của test trước, và class nào dùng log thì không nhìn thấy trên constructor (Hidden Dependency).
- **Một object `CallLog` tạo trong `Main`, truyền vào từng service:** phải sửa constructor, nhưng mỗi `Main` có log
  riêng, và nhìn constructor là biết class nào ghi log.

Chọn `CallLog` truyền vào.

### `findBySku` bị gọi ở đâu

| Chỗ gọi                                     | Số lần cho mỗi SKU            |
|---------------------------------------------|-------------------------------|
| `CartService.addToCart`                     | 1 lần mỗi lệnh `cart add`     |
| `CartService.showCart`                      | 1 lần, thêm 1 nếu có BUY2GET1 |
| `OrderService.checkout`: vòng kiểm tra kho  | 1 lần                         |
| `OrderService.checkout`: tính BUY2GET1      | 1 lần nếu có mã               |
| `OrderService.checkout`: vòng lưu dòng hàng | 1 lần                         |
| `ProductService.getProduct`                 | 1 lần mỗi lệnh `product show` |

### Đặt cache ở đâu

- Trong `CartService` / `OrderService`: phải sửa 2 service, mỗi cái một cache riêng, và cả hai phải tự biết lúc nào cần
  xoá.
- **Trong `ProductRepository`:** mọi lần đọc và mọi lần ghi sản phẩm (`insert`, `reduceStock`, `increaseStock`) đều đi
  qua class này. Xoá cache ngay trong hàm ghi thì không ai bên ngoài phải nhớ xoá, và không service nào phải sửa.

Chọn `ProductRepository`. Bộ đếm truy vấn cũng đặt ở đây.

## Giải pháp đề xuất

### `CallLog` (class mới)

Giữ `List<String>`, có 2 hàm: `add(String line)` và `show()` (nối bằng `\n`). `Main` tạo một object duy nhất rồi truyền
vào `PaymentService`, `EmailService`, `SmsService` và `ShopController`.

### `PaymentService`

- Thêm field `downRemaining`. `setDown(n)` đặt `mode = "down"` và `downRemaining = n`.
- Hàm `nextResult()` đọc chế độ rồi trả `"OK"` / `"DECLINED"` / `"DOWN"`. Ở chế độ `down` thì giảm bộ đếm, về 0 thì
  chuyển `mode` sang `ok`.
- Hàm `attempt(gateway, amount, orderRef)` thử **một lần**. FakePay trả thẳng `nextResult()`. QuickPay dịch kết quả sang
  sandbox code (`0` / `51` / `91`), gọi `charge` với `orderRef`, rồi dịch code trả về ngược lại.
- Hàm `callWithRetry(kind, gateway, amount)`: sinh `orderRef` **một lần**, lặp tối đa 3 lần, mỗi lần ghi một dòng log.
  `OK` thì trả `true`, `DECLINED` thì trả `false` ngay, hết 3 lần thì trả `false`.
- `pay` và `refund` giữ chữ ký cũ, bên trong gọi `callWithRetry`. Luật đơn 0đ và luật QuickPay không hoàn tiền giữ
  nguyên, kiểm tra **trước** khi gọi cổng.

### `SmsService`

- Thêm chế độ `down` với `downRemaining`. `fail` = luôn `DOWN`.
- Hàm riêng `send(kind, customer, orderId, message)`: lặp tối đa 3 lần, mỗi lần ghi log. `OK` thì in `[SMS]` rồi dừng,
  hết 3 lần thì ném `SMS_GATEWAY_DOWN` như cũ.
- `sendOrderConfirmation` và `sendOrderCancellation` gọi `send`.

### `EmailService`

Nhận `CallLog`. Mỗi hàm gửi xong ghi một dòng `EMAIL ... attempt=1 OK`.

### `ProductRepository`

- Thêm `Map<String, Product> cache` và `int queryCount`.
- `findBySku`: có trong cache thì trả luôn. Không có thì `SELECT`, tăng `queryCount`, tìm thấy thì cất vào cache.
- `insert`, `reduceStock`, `increaseStock`: ghi xong thì `cache.remove(sku)`.
- Thêm `getQueryCount()` và `resetQueryCount()`.

### `ProductService`

Thêm `productQueries()` và `resetStats()`, chuyển tiếp xuống repository.

### `ShopController` và `Main`

- `payment set down <n>`, `sms set down <n>`, `log show`, `stats product-queries`, `stats reset`.
- `ShopController` nhận thêm `CallLog`.
- `Main` tạo `CallLog`, truyền vào 3 service và `ShopController`.

## Chỗ phải sửa

| File                                | Việc                                                                                                                     |
|-------------------------------------|--------------------------------------------------------------------------------------------------------------------------|
| `service/CallLog.java` (mới)        | Danh sách dòng log                                                                                                       |
| `service/PaymentService.java`       | Constructor nhận `CallLog`; chế độ `down`; `nextResult`, `attempt`, `callWithRetry`; `pay`, `refund` gọi `callWithRetry` |
| `service/SmsService.java`           | Constructor nhận `CallLog`; chế độ `down`; hàm `send` có retry và log                                                    |
| `service/EmailService.java`         | Constructor nhận `CallLog`; log ở 2 hàm                                                                                  |
| `repository/ProductRepository.java` | Import; cache, bộ đếm, xoá cache ở 3 hàm ghi                                                                             |
| `service/ProductService.java`       | `productQueries`, `resetStats`                                                                                           |
| `controller/ShopController.java`    | Field + constructor `CallLog`; sửa `payment set`, `sms set`; thêm `log show`, `stats`                                    |
| `Main.java`                         | Tạo `CallLog`, truyền vào 4 chỗ                                                                                          |
| `MainE2ETest.java`                  | Nested class `Cr8LogRetryCache` (13 test)                                                                                |

`OrderService` và `CartService` **không sửa**.

## Cái giá còn lại

- **Hai vòng retry gần giống nhau**, một trong `PaymentService`, một trong `SmsService`. Số 3 lần thử viết ở 2 chỗ. Thêm
  kênh thứ ba cần retry là bản sao thứ ba.
- **Định dạng dòng log rải ở 3 class.** Muốn đổi định dạng, ví dụ thêm thời gian, phải sửa 3 class.
- **Mỗi service giờ làm 3 việc:** gọi ra ngoài, thử lại, ghi log. Đổi luật retry hay đổi cách log đều phải mở class đang
  gọi cổng.
- **Cache dùng chung object `Product`.** Nếu ai đó gọi setter trên sản phẩm lấy từ cache, cache bị sửa theo mà database
  không đổi. Hiện chưa chỗ nào làm vậy.
- **Cache chỉ đúng khi mọi thay đổi đi qua `ProductRepository`.** Sửa bảng `products` từ chỗ khác (SQL tay, một instance
  khác của chương trình) thì cache trả dữ liệu cũ cho tới khi khởi động lại.
- **Chế độ `down` dùng chung cho thu và hoàn tiền.** `payment set down 2` rồi thu một lần OK, thì lần hoàn tiền sau đó
  không còn `DOWN` nữa. Bộ đếm là trạng thái ẩn bên trong `PaymentService`.
- **`orderRef` cố định chỉ đúng về nguyên tắc.** SDK QuickPay sandbox không kiểm tra trùng mã, nên test không chứng minh
  được là không trừ tiền hai lần.

## Hướng lâu dài

- **Decorator:** `LoggingPaymentGateway`, `RetryingPaymentGateway` bọc quanh cổng thật. Log và retry viết một lần, áp
  cho mọi cổng và mọi kênh. Service gọi cổng không biết có log hay retry.
- **Proxy:** `CachingProductRepository` bọc `ProductRepository`. Repository thật chỉ lo SQL.
- **S1 (Single Responsibility):** gọi cổng, thử lại, ghi log là 3 lý do thay đổi khác nhau, nên tách thành 3 class.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 98, Failures: 11, Errors: 0, Skipped: 0
```

11 trên 13 test CR8 đỏ, vì `log show`, `stats` và chế độ `down` chưa tồn tại. Hai test **xanh ngay từ đầu**, là lưới an
toàn: thêm cache mà quên xoá cache ở một hàm ghi nào đó thì chúng sẽ đỏ.

| Test                   | Vì sao đã xanh                                                  |
|------------------------|-----------------------------------------------------------------|
| `cacheSeesStockChange` | Chưa có cache, lần nào cũng đọc database, nên luôn thấy kho mới |
| `cacheSeesNewProduct`  | Như trên, luôn thấy sản phẩm vừa thêm                           |

### Sau khi sửa code

```
[INFO] Tests run: 98, Failures: 0, Errors: 0, Skipped: 0
```

Các test cũ của CR5, CR6, CR7 dùng `payment set fail` / `sms set fail` vẫn xanh, không phải sửa.

### Thống kê commit

Commit `fa91906` (`cr8: log external calls, retry transient failures, cache products`). Lệnh:
`git --no-pager show --stat HEAD`

```
commit fa919068700a137147320677bdcdb16a9f001edc (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 14:23:53 2026 +0700

    cr8: log external calls, retry transient failures, cache products

 src/main/java/io/github/tuantha8203/Main.java                         |   9 +++++----
 src/main/java/io/github/tuantha8203/controller/ShopController.java    |  27 ++++++++++++++++++++++++-
 src/main/java/io/github/tuantha8203/repository/ProductRepository.java |  32 +++++++++++++++++++++++++++++-
 src/main/java/io/github/tuantha8203/service/CallLog.java              |  19 ++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/EmailService.java         |  11 ++++++++++-
 src/main/java/io/github/tuantha8203/service/PaymentService.java       | 125 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++----------------------------------
 src/main/java/io/github/tuantha8203/service/ProductService.java       |  12 ++++++++++-
 src/main/java/io/github/tuantha8203/service/SmsService.java           |  56 +++++++++++++++++++++++++++++++++++++++++++++-------
 src/test/java/io/github/tuantha8203/MainE2ETest.java                  | 153 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 9 files changed, 392 insertions(+), 52 deletions(-)
```

### Số liệu

| Chỉ số                                                                   | Giá trị                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
|--------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                                                                  | 9: 7 file code cũ sửa + 1 file mới (`CallLog`) + 1 test                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| Số dòng                                                                  | +392 -52                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| Code cũ phải sửa                                                         | Số dòng đổi: `PaymentService` 125, `SmsService` 56, `ProductRepository` 32, `ShopController` 27, `ProductService` 12, `EmailService` 11, `Main` 9 (tổng +220 -52)                                                                                                                                                                                                                                                                                                                                                                             |
| File mới                                                                 | `CallLog` +19                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| Test                                                                     | +153 (13 test mới)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| Số chỗ phải sửa                                                          | 35: `PaymentService` 7 (constructor, `setDown`, `pay`, `refund`, `callWithRetry`, `attempt`, `nextResult`), `ProductRepository` 7 (import, field cache + bộ đếm, `insert`, `findBySku`, `reduceStock`, `increaseStock`, 2 hàm bộ đếm), `SmsService` 6 (constructor, `setDown`, 2 hàm gửi, `send`, `nextResult`), `Main` 5 (tạo `CallLog`, 3 service, `ShopController`), `ShopController` 4 (field + constructor, `payment set`, `sms set`, 3 lệnh mới), `EmailService` 3 (constructor, 2 hàm gửi), `ProductService` 2, 1 file mới (`CallLog`) |
| Số chỗ sửa trong logic nghiệp vụ (`OrderService`, `CartService`)         | 0                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| `findBySku` thật sự chạy khi `cart add` 2 SKU + `cart show` + `checkout` | 8 → 2                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                         |
| Bug                                                                      | 0                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                             |
| Rủi ro                                                                   | Retry và log lặp ở 2–3 class; cache sai nếu bảng `products` bị sửa ngoài `ProductRepository`                                                                                                                                                                                                                                                                                                                                                                                                                                                  |

### Ghi chú

- **Logic nghiệp vụ không phải sửa dòng nào**, vì log, retry, cache đều đặt bên trong class đang gọi ra ngoài hoặc đang
  đọc database. Đổi lại, 7 file hạ tầng phải sửa, cộng 1 file mới, tổng **35 chỗ**. Đây là CR có nhiều chỗ sửa nhất
  trong cả 13 CR, dù không thêm tính năng nghiệp vụ nào (Shotgun Surgery).
- **`PaymentService` gần như viết lại** (125 dòng đổi). Class này giờ làm 4 việc: chọn cổng, giả lập kết quả, thử lại,
  ghi log. Mỗi việc là một lý do thay đổi riêng (Divergent Change).
- **Lặp code:** vòng retry có 2 bản (`PaymentService.callWithRetry`, `SmsService.send`). `MAX_ATTEMPTS = 3`, `setDown`,
  khối xử lý chế độ `down` trong `nextResult` cũng mỗi thứ 2 bản. Định dạng dòng log nằm ở 3 class (Duplicated Code).
- **Kết quả là chuỗi `"OK"` / `"DECLINED"` / `"DOWN"`**, chế độ là chuỗi `"ok"` / `"fail"` / `"random"` / `"down"`. Gõ
  sai một chữ là rơi vào nhánh `random` mà không có lỗi biên dịch (Primitive Obsession).
- **`downRemaining` chỉ có nghĩa khi `mode` là `"down"`.** Ở mọi chế độ khác thì field này nằm đó vô nghĩa (Temporary
  Field).
- **Cùng chữ `fail`, hai nghĩa khác nhau:** với thanh toán là `DECLINED`, với SMS là `DOWN`. Người đọc phải mở từng
  class mới biết.
- **Cache đặt trong `ProductRepository`** nên 3 hàm ghi tự xoá cache, không service nào phải nhớ. Hai test lưới an toàn
  xanh trước và sau khi sửa, chứng minh không có lần đọc nào bị dữ liệu cũ.

## Sau refactor

Làm lại ở plan P5. **Phạm vi nhỏ hơn bản thô:** nhánh này chưa có SMS (CR6) và hoàn tiền (CR7), nên chỉ có log `PAY`, `EMAIL`, thử
lại khi thanh toán, và cache. Vì vậy đừng so trực tiếp số dòng. Số liệu tính sau bước đổi `boolean` thành `PaymentResult`.

| Chỉ số                                          | Bản thô (có cả SMS và hoàn tiền)                                                                                        | Sau refactor                                                                     |
|-------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------|
| Số file                                         | 9                                                                                                                       | 13: 3 code cũ + 7 class mới + 3 test                                             |
| Số dòng                                         | +392 -52 (code cũ +220 -52)                                                                                             | +567 -7 (code cũ +47 -6)                                                         |
| Số chỗ phải sửa                                 | 35                                                                                                                      | 11 đoạn (`git diff -U0`) trong `Main`, `ShopController`, `PaymentSimulator`      |
| Số vòng lặp retry                               | 2                                                                                                                       | 1, bọc được mọi cổng                                                             |
| Định dạng dòng log nằm ở mấy class              | 3                                                                                                                       | 2: `LoggingPaymentGateway`, `LoggingNotifier`                                    |
| Cổng và `JdbcProductRepository` có phải sửa     | Có                                                                                                                      | Không                                                                            |
| Thêm kênh mới cần log + retry tốn bao nhiêu chỗ | Viết lại vòng retry, `MAX_ATTEMPTS`, chế độ `down`, `setDown`, dòng log trong class mới; sửa `Main` và `ShopController` | Cổng thanh toán: bọc thêm ở `Main`. SMS: vẫn phải viết lớp thử lại cho `Notifier` |
| Đọc `products` khi 2 `cart add`, `cart show`, `checkout` | 8 → 2                                                                                                          | 10 → 2 (nhiều hơn 8 vì có thêm luật của CR11)                                    |
| Bug / rủi ro                                    | 0 bug; retry và log lặp ở 2–3 class                                                                                     | 0 bug; thứ tự bọc sai thì compiler không báo, chỉ test bắt được                  |

Log và thử lại SMS đã được làm bù ở plan P11: thêm `RetryingNotifier`, dùng lại `LoggingNotifier` và hàm `Retry`.
