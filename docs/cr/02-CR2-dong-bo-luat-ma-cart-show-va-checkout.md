# CR2: Đồng bộ luật áp mã giữa `cart show` và `checkout`

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** S1 (Single Responsibility), F3 (Hàm thuần), P8 (Specification)

## Yêu cầu

Khách phàn nàn: đã dùng mã SALE10 cho đơn trước, hôm nay xem giỏ với SALE10 vẫn thấy được giảm, bấm thanh toán thì bị
báo mã đã dùng. Mã hết lượt cũng bị tương tự: `cart show` vẫn cho giảm, còn `checkout` báo `COUPON_USAGE_LIMIT_REACHED`.

### 1. `cart show` phải theo đúng luật của `checkout`

Cùng khách, cùng giỏ, cùng mã thì `cart show` và `checkout` phải cho cùng kết quả về mã. `cart show` phải trả về:

| Trường hợp          | Kết quả                            |
|---------------------|------------------------------------|
| Khách đã dùng mã đó | `ERROR COUPON_ALREADY_USED`        |
| Mã đã hết lượt      | `ERROR COUPON_USAGE_LIMIT_REACHED` |

### 2. Thứ tự kiểm tra

Giống hệt `checkout`: `NOT_FOUND` → `EXPIRED` → `MIN_ORDER_NOT_MET` → `ALREADY_USED` → `USAGE_LIMIT_REACHED`. Không đổi
hành vi của `checkout`.

### Ví dụ

| Bước | Lệnh                                                  | Trước CR2                                        | Sau CR2                     |
|------|-------------------------------------------------------|--------------------------------------------------|-----------------------------|
| 1    | `coupon add SALE10 PERCENT 10 50000 2099-12-31 0 100` | `OK coupon SALE10`                               | như cũ                      |
| 2    | `cart add alice SKU1 1`                               | `OK cart alice SKU1 1`                           | như cũ                      |
| 3    | `checkout alice SALE10`                               | `OK order 1 total=165000`                        | như cũ                      |
| 4    | `cart add alice SKU1 2`                               | `OK cart alice SKU1 2`                           | như cũ                      |
| 5    | `cart show alice SALE10`                              | `subtotal=300000`, `discount=30000`... (**sai**) | `ERROR COUPON_ALREADY_USED` |
| 6    | `checkout alice SALE10`                               | `ERROR COUPON_ALREADY_USED`                      | như cũ                      |

### Test

| Test                               | Kiểm tra                                                                    |
|------------------------------------|-----------------------------------------------------------------------------|
| `cartShowCouponAlreadyUsed`        | Đúng bug khách phàn nàn: đã dùng mã → `cart show` báo `COUPON_ALREADY_USED` |
| `cartShowCouponUsageLimitReached`  | Mã hết lượt → `cart show` báo `COUPON_USAGE_LIMIT_REACHED`                  |
| `minOrderCheckedBeforeAlreadyUsed` | Chưa đủ đơn tối thiểu thì báo `MIN_ORDER_NOT_MET`, dù khách đã dùng mã      |
| `otherCustomerCanStillUseCoupon`   | Không chặn nhầm khách khác                                                  |

## Phân tích

### Vì sao có bug này

Không ai cố tình viết sai. Lúc làm tính năng 4 (`cart show` có mã) chưa có bảng `orders`, nên chưa kiểm tra được "đã
dùng" và "hết lượt". Tới tính năng 5 (`checkout`), hai luật đó được thêm vào `OrderService`, và không ai quay lại thêm
vào `CartService`. Không có gì trong code nhắc rằng còn một nơi thứ hai cũng đang kiểm tra mã.

Luật áp mã có **hai bản sao**, và hai bản sao đã trôi lệch nhau. CR1 suýt gặp chuyện này (quên sửa một nơi là lệch). CR2
là trường hợp nó **đã xảy ra thật**.

### Luật nào đang thiếu

| Luật                         | `CartService.showCart` | `OrderService.checkout` |
|------------------------------|------------------------|-------------------------|
| `COUPON_NOT_FOUND`           | ✓                     | ✓                      |
| `COUPON_EXPIRED`             | ✓                     | ✓                      |
| `COUPON_MIN_ORDER_NOT_MET`   | ✓                     | ✓                      |
| `COUPON_ALREADY_USED`        | ✗                     | ✓                      |
| `COUPON_USAGE_LIMIT_REACHED` | ✗                     | ✓                      |

Thiếu **hai** luật, không phải một. Cả hai đều cần đếm đơn trong bảng `orders`, tức là cần `OrderRepository`.

### Những điểm dễ bỏ sót

- **Phải sửa `Main`.** Constructor của `CartService` đổi (thêm `OrderRepository`), nên chỗ lắp ráp trong `Main` cũng
  phải đổi theo. Không sửa thì không biên dịch được.
- **`CartService` phải biết tới đơn hàng.** Service giỏ hàng giờ phụ thuộc `OrderRepository`, constructor lên 4 tham số.
- **Vá xong vẫn còn hai bản sao.** Hai bản giờ giống nhau, nhưng chỉ tới lần sửa tiếp theo. Thêm luật thứ sáu (ví dụ "mã
  chỉ cho khách VIP") lại phải nhớ sửa hai nơi.
- **Phần tính discount vẫn bị chép ở hai nơi.** CR2 chỉ đồng bộ phần kiểm tra luật. Phần tính tiền `PERCENT` / `FIXED` /
  `FREESHIP` / `BUY2GET1` vẫn là hai bản riêng.

## Giải pháp đề xuất

Vá nhanh, giữ nguyên cấu trúc hai bản sao.

### `CartService`

- Thêm field `OrderRepository`, thêm tham số vào constructor.
- Chép 2 khối kiểm tra `ALREADY_USED` và `USAGE_LIMIT_REACHED` từ `checkout` vào `showCart`, đặt ngay sau khối
  `MIN_ORDER_NOT_MET`.

### `Main`

Truyền thêm `orderRepository` khi tạo `CartService`.

## Chỗ phải sửa

| File                       | Việc                                                                                                |
|----------------------------|-----------------------------------------------------------------------------------------------------|
| `service/CartService.java` | Import `OrderRepository`; thêm field; thêm tham số constructor; chép 2 khối kiểm tra vào `showCart` |
| `Main.java`                | Truyền thêm `orderRepository` khi tạo `CartService`                                                 |
| `MainE2ETest.java`         | Nested class `Cr2CartShowMatchesCheckout` (4 test)                                                  |

## Cái giá còn lại

- **Luật áp mã vẫn 2 bản sao.** Giống nhau hôm nay không có nghĩa là giống nhau sau lần sửa tới.
- **Phần tính discount cũng 2 bản sao.**
- **`CartService` phụ thuộc `OrderRepository`.** Service giỏ hàng phải biết cách đếm đơn hàng.
- **Mỗi lần một service cần thêm dữ liệu**, constructor phình thêm và `Main` phải sửa theo.

## Hướng lâu dài

- **S1 (Single Responsibility):** phần "kiểm tra mã và tính giảm giá" chuyển vào một chỗ dùng chung. Cả `showCart` và
  `checkout` cùng gọi, nên hai nơi không thể lệch nhau.
- **F3 (Hàm thuần):** phần tính giảm giá nhận đủ dữ liệu đầu vào và trả về kết quả, không tự đọc database. Test được mà
  không cần `OrderRepository`.
- **P8 (Specification):** mỗi luật là một Specification ghép được. Thêm luật thứ sáu là thêm một Specification vào danh
  sách, sửa đúng một nơi.

Trên `naive-cr` không làm cách này, vì nó chính là refactor.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Failures:
[ERROR]   MainE2ETest.cartShowCouponAlreadyUsed expected: <ERROR COUPON_ALREADY_USED> but was: <subtotal=300000
discount=30000
shipping=30000
total=300000>
[ERROR]   MainE2ETest.cartShowCouponUsageLimitReached expected: <ERROR COUPON_USAGE_LIMIT_REACHED> but was: <subtotal=150000
discount=15000
shipping=30000
total=165000>
[ERROR] Tests run: 42, Failures: 2, Errors: 0, Skipped: 0
```

2 trên 4 test CR2 đỏ, đúng 2 luật đang thiếu. Hai test **xanh ngay từ đầu**, vì code cũ đã đúng ở những chỗ đó:

| Test                               | Vì sao đã xanh                                                                                             |
|------------------------------------|------------------------------------------------------------------------------------------------------------|
| `minOrderCheckedBeforeAlreadyUsed` | `cart show` đã kiểm tra đơn tối thiểu, và chưa kiểm tra "đã dùng", nên báo `MIN_ORDER_NOT_MET` như kỳ vọng |
| `otherCustomerCanStillUseCoupon`   | `cart show` chưa chặn ai, nên khách khác vẫn được giảm như kỳ vọng                                         |

### Sau khi sửa code

```
[INFO] Tests run: 42, Failures: 0, Errors: 0, Skipped: 0
```

### Thống kê commit

Commit `80fc41a` (`cr2: cart show checks coupon usage like checkout`). Lệnh: `git show --stat`

```
 src/main/java/io/github/tuantha8203/Main.java                |  2 +-
 src/main/java/io/github/tuantha8203/service/CartService.java | 12 +++++++++++-
 src/test/java/io/github/tuantha8203/MainE2ETest.java         | 42 ++++++++++++++++++++++++++++++++++++++++++
 3 files changed, 54 insertions(+), 2 deletions(-)
```

### Số liệu

| Chỉ số                        | Giá trị                                                                                                                              |
|-------------------------------|--------------------------------------------------------------------------------------------------------------------------------------|
| Số file                       | 3: 2 file code cũ sửa + 1 test                                                                                                       |
| Số dòng                       | +54 -2                                                                                                                               |
| Code cũ phải sửa              | `CartService` +11 -1, `Main` +1 -1 (tổng +12 -2). Dòng bị xoá là constructor cũ và dòng tạo `CartService` cũ trong `Main`.           |
| Test                          | +42 (4 test mới)                                                                                                                     |
| Số chỗ phải sửa | 5: `CartService` 4 (import, field, constructor, 2 khối kiểm tra), `Main` 1                                                           |
| Bug                           | 0 bug mới (quên sửa `Main` thì compiler báo ngay). CR2 sửa 1 bug có sẵn: `cart show` bỏ qua `ALREADY_USED` và `USAGE_LIMIT_REACHED`. |
| Rủi ro                        | Luật áp mã và phần tính discount vẫn 2 bản sao                                                                                       |

### Ghi chú

- **CR2 là bug sinh ra từ chính Duplicated Code.** Luật được chép ra hai nơi ở hai thời điểm khác nhau, rồi chỉ một nơi
  được cập nhật (Duplicated Code).
- **Vá nhanh làm hai bản sao giống nhau trở lại, nhưng không ngăn chúng lệch lần nữa.** Số bản sao không giảm. Luật thứ
  sáu vẫn phải sửa hai nơi (Shotgun Surgery).
- **Service giỏ hàng phải biết về đơn hàng.** `CartService` phụ thuộc `OrderRepository` chỉ để đếm số lần dùng mã. Mỗi
  lần một service cần thêm dữ liệu là constructor phình thêm và `Main` phải sửa theo, đã gặp ở tính năng 4 và giờ gặp
  lại (Inappropriate Intimacy).
- **Dán đè cả file làm mất comment.** Lần đầu dán đè cả `CartService` làm mất comment đã viết trong file, phải reset
  commit rồi làm lại. Với file đã từng sửa, chỉ thêm đúng đoạn cần thêm.

## Sau refactor

Làm lại trên nhánh `refactor`, sau khi S1 đã gom phần tính tiền vào `PricingService`. Số liệu chỉ tính riêng CR2, không
tính bước gom code.

| Chỉ số                              | Bản thô                           | Sau refactor                                       |
|-------------------------------------|-----------------------------------|----------------------------------------------------|
| Số file                             | 3                                 | 6: 4 code + 1 test + 1 file golden                 |
| Số dòng                             | +54 -2 (code cũ +12 -2)           | +62 -29 (code +18 -21)                             |
| Số chỗ phải sửa                     | 5                                 | 12: `PricingService` 5, `OrderService` 4, `Main` 2, `CartService` 1 |
| Số bản sao của luật áp mã           | 2 (`showCart`, `checkout`)        | 1 (`PricingService`)                               |
| Thêm luật thứ sáu tốn bao nhiêu chỗ | 2 (mỗi service một khối kiểm tra) | 1 (`PricingService.findUsableCoupon`)              |

Lần này tốn nhiều chỗ hơn bản thô, vì bản thô chép thêm một bản sao, còn ở đây là **chuyển** luật sang chỗ mới: vừa xóa
ở `OrderService`, vừa thêm ở `PricingService`. Đó là chi phí trả một lần. Phần rẻ đi nằm ở hai dòng cuối của bảng.
