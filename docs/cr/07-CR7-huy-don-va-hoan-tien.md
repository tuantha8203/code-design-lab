# CR7: Huỷ đơn và hoàn tiền

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** P10 (State), P11 (Observer), S3 (Liskov Substitution), S4 (Interface Segregation)

## Yêu cầu

Cho phép huỷ đơn **chưa giao** và hoàn tiền cho khách. Huỷ đơn phải trả lại mọi thứ mà `checkout` đã lấy đi.

### 1. Lệnh mới

```
order cancel <id>   →   OK order <id> CANCELLED
```

### 2. Luật chuyển trạng thái

| Từ         | Lệnh             | Sang        |
|------------|------------------|-------------|
| `PAID`     | `order ship`     | `SHIPPING`  |
| `SHIPPING` | `order complete` | `COMPLETED` |
| `PAID`     | `order cancel`   | `CANCELLED` |

Mọi chuyển khác đều bị từ chối, trả về `ERROR INVALID_STATUS`, đơn giữ nguyên. Ví dụ: giao đơn hai lần, hoàn tất đơn
chưa giao, huỷ đơn đang giao, huỷ hai lần, giao đơn đã huỷ.

### 3. Huỷ đơn phải trả lại

| # | Việc                | Ghi chú                                                            |
|---|---------------------|--------------------------------------------------------------------|
| a | Hoàn tiền `total`   | Qua **đúng cổng đã thu tiền đơn đó**. Đơn 0đ thì không gọi cổng.   |
| b | Cộng lại kho        | Từng dòng hàng của đơn.                                            |
| c | Trừ lại điểm thưởng | Đúng số đã cộng lúc checkout: `total / 10000`.                     |
| d | Trả lại mã giảm giá | Khách đó dùng lại được mã. Lượt dùng tính cho `maxUses` giảm đi 1. |
| e | Báo cho khách       | Gửi email và SMS báo huỷ. Lỗi chỉ ghi log, giống CR6.              |

Không đảo ngược: giỏ hàng (không khôi phục giỏ cũ), dòng `orders` / `order_lines` / `order_coupons` (giữ làm lịch sử).

### 4. Thứ tự kiểm tra lỗi

| # | Điều kiện                                            | Kết quả                      |
|---|------------------------------------------------------|------------------------------|
| 1 | Không có đơn                                         | `ERROR ORDER_NOT_FOUND`      |
| 2 | Đơn không ở `PAID`                                   | `ERROR INVALID_STATUS`       |
| 3 | Đơn trả bằng QuickPay (SDK không có hoàn tiền)       | `ERROR REFUND_NOT_SUPPORTED` |
| 4 | Cổng FakePay hoàn tiền thất bại (`payment set fail`) | `ERROR REFUND_FAILED`        |

Lỗi 1–4 thì **không thay đổi gì cả**: đơn vẫn `PAID`, kho, điểm, mã giữ nguyên.

### 5. Báo cáo bỏ qua đơn `CANCELLED`

`report revenue`, `report top-products`, `report discounts`. Riêng `report export csv` giữ nguyên (xem "Cái giá còn
lại").

### Ví dụ

| Bước                          | Kết quả                                                                                                             |
|-------------------------------|---------------------------------------------------------------------------------------------------------------------|
| alice mua 2 × SKU1 với SALE10 | subtotal 300.000, discount 30.000, ship 30.000, total 300.000; kho SKU1 còn 8; alice 30 điểm; SALE10 đã dùng 1 lượt |
| `order cancel 1`              | `OK order 1 CANCELLED`                                                                                              |
| Sau khi huỷ                   | kho SKU1 về 10; alice 0 điểm; alice dùng lại được SALE10; `report revenue` hôm nay: `orders=0 total=0`              |
| `order cancel 1` lần nữa      | `ERROR INVALID_STATUS`                                                                                              |
| `order ship 1`                | `ERROR INVALID_STATUS`                                                                                              |

### Test

| Test                             | Kiểm tra                                                          |
|----------------------------------|-------------------------------------------------------------------|
| `cancelPaidOrder`                | Huỷ đơn `PAID` → `OK`, `order show` ra `CANCELLED`                |
| `cancelUnknownOrder`             | Đơn không tồn tại → `ORDER_NOT_FOUND`                             |
| `cannotCancelShipping`           | Đơn đang giao → `INVALID_STATUS`                                  |
| `cannotCancelTwice`              | Huỷ lần 2 → `INVALID_STATUS`                                      |
| `cannotShipCancelled`            | Giao đơn đã huỷ → `INVALID_STATUS`                                |
| `cannotShipTwice`                | Giao lần 2 → `INVALID_STATUS`                                     |
| `cannotCompletePaidOrder`        | Hoàn tất đơn chưa giao → `INVALID_STATUS`                         |
| `cancelRestoresStock`            | Kho trở lại như trước khi mua                                     |
| `cancelRemovesPoints`            | Điểm trở lại như trước khi mua                                    |
| `cancelFreesCoupon`              | Khách dùng lại được mã; mã `maxUses = 1` dùng được cho khách khác |
| `refundFailChangesNothing`       | `payment set fail` → `REFUND_FAILED`, mọi thứ giữ nguyên          |
| `quickPayOrderCannotBeCancelled` | Đơn QuickPay → `REFUND_NOT_SUPPORTED`, mọi thứ giữ nguyên         |
| `reportsExcludeCancelled`        | Doanh thu, top sản phẩm, giảm giá theo mã không tính đơn huỷ      |

## Phân tích

### `checkout` đã làm những gì

| # | Việc trong `checkout` | Khi huỷ                                |
|---|-----------------------|----------------------------------------|
| 1 | Trừ tiền qua cổng     | **Đảo**: hoàn tiền                     |
| 2 | Lưu `orders`          | Giữ, đổi trạng thái                    |
| 3 | Lưu `order_lines`     | Giữ làm lịch sử                        |
| 4 | Trừ kho               | **Đảo**: cộng lại kho                  |
| 5 | Lưu `order_coupons`   | Giữ, nhưng không còn tính là "đã dùng" |
| 6 | Xoá giỏ               | Không đảo                              |
| 7 | Cộng điểm             | **Đảo**: trừ lại điểm                  |
| 8 | Gửi email, SMS        | Gửi thông báo huỷ                      |

Không có chỗ nào trong code ghi lại danh sách này. Muốn huỷ đúng thì phải đọc hết `checkout` và tự nhớ. Mỗi CR sau thêm
một việc vào `checkout` cũng phải nhớ thêm vào phần huỷ.

### Trạng thái là chuỗi tự do, không có luật

- Chuỗi `"PAID"`, `"SHIPPING"`, `"COMPLETED"` nằm rải rác trong `OrderService` và `ShopController`.
- `shipOrder` và `completeOrder` chỉ kiểm tra đơn có tồn tại hay không, rồi ghi đè trạng thái. Hiện có thể hoàn tất đơn
  chưa giao, giao một đơn hai lần. Đây là lỗi có sẵn từ tính năng 8.
- Thêm `CANCELLED` thì mỗi lệnh đổi trạng thái phải tự biết mình được đi từ đâu.

### Hệ thống không biết đơn trả bằng cổng nào

`gateway` là một biến trong `PaymentService`, đổi bằng `payment gateway ...` bất cứ lúc nào. Bảng `orders` không lưu
cổng. Nếu hoàn tiền "qua cổng đang chọn", một đơn trả bằng QuickPay mà lúc huỷ cổng đang là FakePay sẽ được "hoàn" qua
FakePay, tức khách không nhận được tiền.

### QuickPay không hoàn tiền được

SDK `QuickPayClient` chỉ có `charge`. SDK không được sửa, nên đơn QuickPay không có cách nào hoàn tiền tự động.

### Các truy vấn không biết đơn đã huỷ

5 truy vấn trong `OrderRepository` đếm hoặc cộng mọi đơn, không xét trạng thái:

| Truy vấn                   | Dùng cho               | Nếu không lọc đơn huỷ           |
|----------------------------|------------------------|---------------------------------|
| `countByCoupon`            | Luật `maxUses`         | Mã đã "trả lại" vẫn chiếm lượt  |
| `countByCustomerAndCoupon` | Luật mỗi khách một lần | Khách không dùng lại được mã    |
| `sumRevenueOn`             | Báo cáo doanh thu      | Doanh thu tính cả tiền đã hoàn  |
| `topProducts`              | Báo cáo top sản phẩm   | Hàng đã trả lại vẫn tính là bán |
| `discountsByCoupon`        | Báo cáo giảm giá       | Tiền giảm của đơn huỷ vẫn tính  |

### Trả lại mã: xoá dòng hay lọc

- **Xoá dòng `order_coupons`:** sửa ít truy vấn hơn, nhưng mất lịch sử đơn đó từng dùng mã gì, giảm bao nhiêu.
- **Giữ dòng, lọc theo trạng thái đơn:** phải sửa 3 truy vấn, nhưng giữ đủ lịch sử.

Chọn giữ dòng và lọc.

## Giải pháp đề xuất

### Dữ liệu

- Migration `V8`: thêm cột `payment_gateway` vào `orders`, mặc định `'fakepay'` cho các đơn cũ.
- `Order` có thêm field `paymentGateway`. `checkout` lưu cổng đang dùng lúc thanh toán vào đơn.

### Luật trạng thái

- `shipOrder`: đơn phải `PAID`, nếu không thì `INVALID_STATUS`.
- `completeOrder`: đơn phải `SHIPPING`, nếu không thì `INVALID_STATUS`.
- `cancelOrder`: đơn phải `PAID`, nếu không thì `INVALID_STATUS`.

Mỗi hàm tự kiểm tra bằng `if` và so sánh chuỗi.

### Hoàn tiền

`PaymentService.refund(String gateway, long amount)`:

- `amount == 0` → coi như thành công, không gọi cổng.
- `gateway` là `quickpay` → ném `REFUND_NOT_SUPPORTED`.
- FakePay → theo chế độ `ok` / `fail` / `random`, trả về `true` / `false`.

Cổng được truyền vào từ đơn, không lấy từ biến `gateway` hiện tại.

### Thứ tự trong `cancelOrder`

1. Tìm đơn → `ORDER_NOT_FOUND`.
2. Kiểm tra `PAID` → `INVALID_STATUS`.
3. **Hoàn tiền** → `REFUND_NOT_SUPPORTED` / `REFUND_FAILED`. Đây là bước duy nhất có thể thất bại "bình thường", và nó
   gọi ra ngoài, nên làm **trước** mọi thay đổi trong database. Lỗi ở đây thì chưa có gì thay đổi.
4. **Đổi trạng thái sang `CANCELLED` ngay sau khi hoàn tiền.** Nếu để sau, mà bước giữa bị lỗi, thì đơn vẫn `PAID` và
   lần huỷ sau sẽ **hoàn tiền lần hai**.
5. Cộng lại kho cho từng dòng hàng (`OrderRepository.findLines`, `ProductRepository.increaseStock`).
6. Trừ điểm: gọi `addPoints` với số âm.
7. Gửi email và SMS báo huỷ, mỗi cái một `try / catch`.

### Lọc đơn huỷ

Thêm điều kiện `status <> 'CANCELLED'` vào 5 truy vấn: `countByCoupon`, `countByCustomerAndCoupon`, `sumRevenueOn`,
`topProducts`, `discountsByCoupon`. Những truy vấn đang đọc thẳng `order_coupons` hoặc `order_lines` phải `JOIN orders`
để biết trạng thái.

### Lệnh

`ShopController` thêm nhánh `order cancel`.

## Chỗ phải sửa

| File                                          | Việc                                                                                          |
|-----------------------------------------------|-----------------------------------------------------------------------------------------------|
| `V8__add_payment_gateway_to_orders.sql` (mới) | Thêm cột `payment_gateway`                                                                    |
| `model/Order.java`                            | Field `paymentGateway`, constructor, getter / setter                                          |
| `repository/OrderRepository.java`             | `insert`, `findById`, `findAll` đọc / ghi cột mới; thêm `findLines`; lọc đơn huỷ ở 5 truy vấn |
| `repository/ProductRepository.java`           | Thêm `increaseStock`                                                                          |
| `service/PaymentService.java`                 | Thêm `refund(gateway, amount)`                                                                |
| `service/EmailService.java`                   | Thêm hàm gửi thông báo huỷ                                                                    |
| `service/SmsService.java`                     | Thêm hàm gửi thông báo huỷ                                                                    |
| `service/OrderService.java`                   | `checkout` lưu cổng; `shipOrder`, `completeOrder` kiểm tra trạng thái; thêm `cancelOrder`     |
| `controller/ShopController.java`              | Nhánh `order cancel`                                                                          |
| `MainE2ETest.java`                            | Nested class `Cr7CancelOrder` (13 test)                                                       |

## Cái giá còn lại

- **Không có transaction.** Hoàn tiền xong, đổi trạng thái xong, mà cộng kho lỗi giữa chừng thì kho thiếu và điểm chưa
  trừ. Thứ tự ở trên chỉ chọn cách hỏng ít nguy hiểm nhất: không bao giờ hoàn tiền hai lần, kho thiếu chứ không thừa.
- **Phần huỷ là bản "đảo ngược" viết tay của `checkout`.** CR sau thêm việc vào `checkout` mà quên thêm vào
  `cancelOrder` thì huỷ đơn sẽ trả lại thiếu. Không có gì trong code nhắc điều đó.
- **Luật lọc đơn huỷ lặp ở 5 truy vấn.** Truy vấn thứ sáu viết sau mà quên lọc thì lệch số.
- **Luật trạng thái nằm rải trong 3 hàm**, mỗi hàm một `if` so chuỗi. Thêm trạng thái mới phải xem lại cả 3.
- **`PaymentService` thêm một chỗ phân nhánh theo tên cổng.** `pay` và `refund` đều có
  `if (gateway.equals("quickpay"))`.
- **Cổng không hoàn được tiền vẫn phải có hàm `refund`**, chỉ để ném lỗi.
- **`report export csv` vẫn xuất cả đơn huỷ** mà không có cột trạng thái, nên người đọc CSV không phân biệt được.
- **Đơn QuickPay không huỷ được**, khách phải liên hệ cửa hàng để hoàn tiền thủ công.

## Hướng lâu dài

- **P10 (State):** trạng thái đơn là enum hoặc object. Luật "từ đâu được đi đâu" nằm một chỗ, không rải trong các hàm.
- **S3 (Liskov Substitution), S4 (Interface Segregation):** cổng thanh toán là interface. Cổng nào hoàn tiền được thì có
  thêm khả năng `Refundable`. Không bắt QuickPay giả vờ có `refund` rồi ném lỗi.
- **P11 (Observer):** phát sự kiện "đơn đã huỷ". Kho, điểm, thông báo là các listener, giống "đơn đã thanh toán" ở CR6.
- **Transaction (db-lab):** đổi trạng thái, cộng kho, trừ điểm trong cùng một transaction.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 85, Failures: 13, Errors: 0, Skipped: 0
```

Cả 13 test CR7 đều đỏ:

- 11 test đỏ vì `order cancel` chưa tồn tại (trả về `ERROR UNKNOWN_COMMAND`), hoặc vì báo cáo còn tính đơn đáng lẽ đã
  huỷ.
- `cannotShipTwice` và `cannotCompletePaidOrder` không dùng lệnh `cancel`, nhưng vẫn đỏ. Lý do là `ship` / `complete`
  chưa kiểm tra trạng thái, nên lần giao thứ hai và lần hoàn tất đơn chưa giao đều trả `OK`. Đây là lỗi có sẵn từ tính
  năng 8, test CR7 mới làm nó lộ ra.

### Sau khi sửa code

```
[INFO] Tests run: 85, Failures: 0, Errors: 0, Skipped: 0
```

### Thống kê commit

Commit `bb4af93` (`cr7: cancel order with refund and status rules`). Lệnh: `git --no-pager show --stat HEAD`

```
commit bb4af9381c57a6ceffe6e1c40471b63f608a7443 (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 14:08:17 2026 +0700

    cr7: cancel order with refund and status rules

 src/main/java/io/github/tuantha8203/controller/ShopController.java    |   9 +++++++++
 src/main/java/io/github/tuantha8203/model/Order.java                  |  12 +++++++++++-
 src/main/java/io/github/tuantha8203/repository/OrderRepository.java   |  80 +++++++++++++++++++++++++++++++++++++++++--------------------------------------
 src/main/java/io/github/tuantha8203/repository/ProductRepository.java |  12 ++++++++++++
 src/main/java/io/github/tuantha8203/service/EmailService.java         |   4 ++++
 src/main/java/io/github/tuantha8203/service/OrderService.java         |  50 +++++++++++++++++++++++++++++++++++++++++++++++++-
 src/main/java/io/github/tuantha8203/service/PaymentService.java       |  23 +++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/SmsService.java           |  10 ++++++++--
 src/main/resources/db/migration/V8__add_payment_gateway_to_orders.sql |   2 ++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                  | 142 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 10 files changed, 302 insertions(+), 42 deletions(-)
```

### Số liệu

| Chỉ số           | Giá trị                                                                                                                                                                                                                                                                                                                                                     |
|------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file          | 10: 8 file code cũ sửa + 1 migration + 1 test. Không có class mới nào.                                                                                                                                                                                                                                                                                      |
| Số dòng          | +302 -42                                                                                                                                                                                                                                                                                                                                                    |
| Code cũ phải sửa | `OrderRepository` +42 -38, `OrderService` +49 -1, `PaymentService` +23, `ProductRepository` +12, `Order` +11 -1, `ShopController` +9, `SmsService` +8 -2, `EmailService` +4 (tổng +158 -42)                                                                                                                                                                 |
| File mới         | `V8` +2                                                                                                                                                                                                                                                                                                                                                     |
| Test             | +142 (13 test mới)                                                                                                                                                                                                                                                                                                                                          |
| Số chỗ phải sửa  | 22: `OrderRepository` 9 (`insert`, `findById`, `findAll`, thêm `findLines`, lọc đơn huỷ ở 5 truy vấn), `OrderService` 4 (`checkout`, `shipOrder`, `completeOrder`, thêm `cancelOrder`), `Order` 3 (field, constructor, getter / setter), `ProductRepository` 1, `PaymentService` 1, `EmailService` 1, `SmsService` 1, `ShopController` 1, 1 file mới (`V8`) |
| Bug              | 1 bug cũ lộ ra và đã sửa: `ship` / `complete` không kiểm tra trạng thái (có từ tính năng 8)                                                                                                                                                                                                                                                                 |
| Rủi ro           | Không có transaction; `cancelOrder` là bản đảo ngược viết tay của `checkout`; luật lọc đơn huỷ lặp 5 lần                                                                                                                                                                                                                                                    |

### Ghi chú

- **Nặng nhất về số file cũ phải sửa, tính tới CR7:** 8 file. CR3 sửa 4 file, CR6 sửa 3. Ở CR7 chỉ có migration là file
  mới, mọi thứ còn lại đều là sửa code cũ (Shotgun Surgery).
- **`OrderService` có thêm một lý do để thay đổi:** vòng đời đơn (giao, hoàn tất, huỷ), bên cạnh mã giảm giá, thanh
  toán, thông báo và điểm thưởng (Divergent Change).
- **Thêm một field vào `Order` kéo theo sửa 3 chỗ tạo `Order`:** `checkout`, `findById`, `findAll`. Constructor 10 tham
  số, toàn `long` và `String` đứng cạnh nhau, truyền nhầm thứ tự thì compiler không phát hiện.
- **Bug cũ lộ ra nhờ CR mới.** Test tính năng 8 chỉ đi đường đúng (`ship` rồi `complete`), nên không ai biết `complete`
  một đơn chưa giao vẫn được. Luật trạng thái mới cần test cho đường sai, và test đường sai mới làm bug lộ ra.
- **Trạng thái vẫn là chuỗi.** `"PAID"`, `"SHIPPING"`, `"COMPLETED"`, `"CANCELLED"` giờ xuất hiện trong `OrderService`,
  `ShopController` và trong SQL (`status <> 'CANCELLED'` ở 5 truy vấn). Gõ sai một chữ là luật sai mà không có lỗi biên
  dịch (Primitive Obsession).
- **Lặp code:** logic chế độ FakePay (`ok` / `fail` / `random`) giờ có 2 bản trong `pay` và `refund`.
  `if (gateway.equals("quickpay"))` có 2 chỗ. Khối `try / catch` thông báo có 4 bản, 2 trong `checkout` và 2 trong
  `cancelOrder` (Duplicated Code, Switch Statements).
- **Test `quickPayOrderCannotBeCancelled` cho thấy vì sao phải lưu cổng vào đơn.** Đơn trả bằng QuickPay, đổi cổng sang
  FakePay rồi mới huỷ. Nếu hoàn tiền theo cổng đang chọn thì FakePay sẽ báo "hoàn thành công", trong khi khách không
  nhận được đồng nào.
- **`OrderRepository` có 38 dòng xoá**, nhiều khả năng phần lớn là do dán nguyên file làm khác cách xuống dòng. Số chỗ
  đổi logic trong file này là 9.

## Sau refactor

Làm lại ở plan P10, sau CR8 (bản thô làm trước). Nhánh này chưa có điểm thưởng và SMS (CR6), nên chưa trừ điểm và chưa nhắn SMS khi
hủy. Số liệu chỉ tính bước cuối. Ba bước dọn đường trước đó (trạng thái thành object, luật `ship` / `complete`, đơn nhớ cổng
thanh toán, `Refundable`) là phần việc không nhỏ và **không** nằm trong bảng này.

| Chỉ số                                                            | Bản thô                                             | Sau refactor                                                                          |
|-------------------------------------------------------------------|-----------------------------------------------------|---------------------------------------------------------------------------------------|
| Số file                                                           | 10                                                  | 20: 13 code cũ + 7 test                                                               |
| Số dòng                                                           | +302 -42 (code cũ +158 -42)                         | +388 -20 (code cũ +105 -14)                                                           |
| Số chỗ phải sửa                                                   | 22                                                  | 23 đoạn (`git diff -U0`; bản thô đo cùng cách là 39)                                  |
| Số truy vấn phải tự nhớ lọc đơn huỷ                               | 5                                                   | 6, thêm truy vấn của luật đơn đầu tiên. Điều kiện lọc viết một lần (`NOT_CANCELLED`)  |
| Luật trạng thái nằm ở mấy chỗ                                     | 3 hàm (`shipOrder`, `completeOrder`, `cancelOrder`) | Mỗi trạng thái một class, không còn `if`                                              |
| Thêm một việc vào `checkout` thì phải nhớ sửa `cancelOrder` không | Có, không có gì trong code nhắc                     | Vẫn có. Mới chỉ có comment nhắc                                                       |
| Bug / rủi ro                                                      | 1 bug cũ lộ ra (đã sửa); không có transaction       | 0 bug mới; vẫn không có transaction                                                   |

Golden master đổi hai dòng có chủ ý: hoàn tất đơn 3 khi chưa giao giờ báo `INVALID_STATUS`.

Thêm so với yêu cầu: đơn đã hủy không tính là đơn đầu tiên trong luật `FIRST_ORDER_LIMIT` của CR11.

Điểm thưởng và SMS khi hủy đơn đã được làm bù ở plan P11, không phải sửa `cancelOrder`.
