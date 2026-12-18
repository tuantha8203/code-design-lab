# CR1: Thêm mã FREESHIP và BUY2GET1

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** S2 (Open/Closed), P1 (Factory), F2 (Mở rộng theo kiểu hay theo thao tác)

## Yêu cầu

Cửa hàng muốn có thêm hai loại mã giảm giá, ngoài `PERCENT` và `FIXED`.

### 1. Hai loại mã mới

| Loại       | Tác dụng                                                                                                                     |
|------------|------------------------------------------------------------------------------------------------------------------------------|
| `FREESHIP` | Phí ship từ 30.000đ về 0. Tiền hàng (`subtotal`) và `discount` giữ nguyên.                                                   |
| `BUY2GET1` | Với **từng sản phẩm** trong giỏ, cứ 3 cái thì 1 cái miễn phí: `discount = (số lượng / 3) × giá`, cộng lại cho mọi dòng hàng. |

### 2. Ràng buộc

- Lệnh `coupon add` giữ nguyên 7 tham số. Với hai loại mới, `value` và `maxDiscount` truyền `0`.
- Luật chung vẫn áp dụng: hạn dùng, đơn tối thiểu, mỗi khách một lần, giới hạn lượt.
- Phải đúng ở cả `cart show <khách> <mã>` lẫn `checkout <khách> <mã>`.

### Ví dụ

| Mã         | Giỏ                 | subtotal  | discount                                            | shipping | total     |
|------------|---------------------|-----------|-----------------------------------------------------|----------|-----------|
| `FREESHIP` | 2 × SKU1            | 300.000   | 0                                                   | 0        | 300.000   |
| `BUY2GET1` | 3 × SKU1            | 450.000   | 150.000                                             | 30.000   | 330.000   |
| `BUY2GET1` | 7 × SKU1 + 2 × SKU2 | 1.850.000 | 300.000 (SKU1 được 2 cái miễn phí, SKU2 không đủ 3) | 30.000   | 1.580.000 |
| `BUY2GET1` | 2 × SKU1 + 1 × SKU2 | 700.000   | 0 (không sản phẩm nào đủ 3 cái)                     | 30.000   | 730.000   |

### Test

| Test                            | Kiểm tra                                                                                     |
|---------------------------------|----------------------------------------------------------------------------------------------|
| `freeShipCartShow`              | `cart show` với FREESHIP → `shipping=0`                                                      |
| `freeShipCheckout`              | `checkout` với FREESHIP → `total=300000`, đơn lưu đúng tổng                                  |
| `freeShipMinOrderNotMet`        | FREESHIP có đơn tối thiểu 500.000đ, giỏ 300.000đ → `COUPON_MIN_ORDER_NOT_MET`                |
| `buy2Get1`                      | 3 × SKU1 → giảm 150.000đ                                                                     |
| `buy2Get1MultipleGroups`        | 7 × SKU1 + 2 × SKU2 → giảm 300.000đ                                                          |
| `buy2Get1NotEnoughOfOneProduct` | 2 × SKU1 + 1 × SKU2 → giảm 0                                                                 |
| `buy2Get1CheckoutAndReport`     | Checkout với BUY2GET1 → `total=330000`; `report discounts` ghi `B2G1 uses=1 discount=150000` |

## Phân tích

### Mã giảm giá đang được tính ở đâu

Luật mã có **2 bản**: `CartService.showCart` và `OrderService.checkout`. Mỗi bản là một chuỗi `if / else if` theo
`type`, mỗi nhánh tính ra một con số `discount`. Thêm 2 loại mã nghĩa là sửa ở cả 2 nơi, mỗi nơi thêm một `if` cho mỗi
loại mới.

### `FREESHIP` không chỉ là thêm một `if`

Các nhánh cũ đều chỉ tính ra `discount`, tức tiền giảm trên subtotal. `FREESHIP` thì đổi **phí ship**, mà phí ship là
`30000` viết cứng **sau** khối `if`. Muốn làm được, phải thêm cờ `freeShip` và sửa dòng tính phí ship, ở cả hai nơi. Bản
thô ngầm hiểu "mã giảm giá = một con số trừ vào subtotal". Loại mã nào không khớp với giả định đó thì phải phá cấu trúc
cũ.

### `BUY2GET1` cần dữ liệu khác các loại cũ

`PERCENT` và `FIXED` chỉ cần subtotal. `BUY2GET1` cần từng dòng hàng (số lượng và giá). Giá đã được dùng rồi bỏ đi trong
vòng lặp tính subtotal, nên phải lặp giỏ và gọi `findBySku` thêm một lần nữa.

### Những điểm dễ bỏ sót

- **Báo cáo không thấy tiền ship được miễn.** `report discounts` cộng cột `discount`, mà FREESHIP có `discount=0`. Báo
  cáo ghi `SHIP0 uses=1 discount=0`, nên admin không biết shop đã miễn bao nhiêu tiền ship. Không test nào bắt được.
- **Tham số vô nghĩa.** `value` và `maxDiscount` không có ý nghĩa với hai loại mới nhưng vẫn bắt buộc truyền.

## Giải pháp đề xuất

### `CartService.showCart` và `OrderService.checkout` (sửa giống nhau ở cả hai)

- Thêm cờ `freeShip`, mặc định `false`.
- Thêm nhánh `else if` cho `FREESHIP`: bật cờ `freeShip`, `discount` giữ 0.
- Thêm nhánh `else if` cho `BUY2GET1`: lặp lại giỏ, gọi `findBySku` cho từng dòng, cộng `(số lượng / 3) × giá`.
- Sửa dòng phí ship: `freeShip` thì 0, không thì 30.000.

Không cần migration (cột `type` là `TEXT`), không sửa lệnh `coupon add`.

## Chỗ phải sửa

| File                        | Việc                                                                         |
|-----------------------------|------------------------------------------------------------------------------|
| `service/CartService.java`  | `showCart`: cờ `freeShip`, nhánh `FREESHIP`, nhánh `BUY2GET1`, dòng phí ship |
| `service/OrderService.java` | `checkout`: cờ `freeShip`, nhánh `FREESHIP`, nhánh `BUY2GET1`, dòng phí ship |
| `MainE2ETest.java`          | Nested class `Cr1NewCouponTypes` (7 test)                                    |

## Cái giá còn lại

- **Luật mã có 2 bản.** Quên sửa một bản thì `cart show` và `checkout` cho kết quả khác nhau, và không có gì trong code
  nhắc rằng còn bản thứ hai.
- **Mỗi loại mã mới là một `if` mới ở 2 nơi.** Chuỗi `if / else if` theo `type` dài ra theo số loại mã.
- **Phí ship 30.000đ viết cứng** ở 2 nơi, chỉ được "tắt" bằng một cờ.
- **`BUY2GET1` đọc sản phẩm thêm một lần** cho mỗi dòng hàng.
- **Báo cáo giảm giá bỏ sót tiền ship được miễn.**
- **`coupon add` bắt truyền tham số vô nghĩa** cho hai loại mới.

## Hướng lâu dài

- **S2 (Open/Closed):** mỗi loại mã là một class. Thêm loại mã là thêm class mới, không chèn `if` vào `showCart` /
  `checkout`.
- **P1 (Factory):** một chỗ duy nhất tạo đúng object mã từ cột `type`.
- **F2 (Mở rộng theo kiểu hay theo thao tác):** mã giảm giá cần nhìn được cả giỏ (từng dòng hàng, tiền hàng, phí ship),
  không chỉ trả về "một con số trừ vào subtotal". Thêm loại mã (kiểu) phải dễ, kể cả loại tác động vào phí ship.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 38, Failures: 5, Errors: 0, Skipped: 0
```

5 trên 7 test CR1 đỏ. Hai test **xanh ngay từ đầu**, do may:

| Test                            | Vì sao đã xanh                                                                            |
|---------------------------------|-------------------------------------------------------------------------------------------|
| `freeShipMinOrderNotMet`        | Code cũ kiểm tra đơn tối thiểu **trước** khi xét loại mã, nên loại mã lạ vẫn báo đúng lỗi |
| `buy2Get1NotEnoughOfOneProduct` | Loại mã lạ không khớp nhánh nào, nên `discount` mặc định bằng 0, đúng với kỳ vọng         |

### Sau khi sửa code

```
[INFO] Tests run: 38, Failures: 0, Errors: 0, Skipped: 0
```

### Thống kê commit

Commit `770bf87` (`cr1: freeship and buy2get1 coupons`). Lệnh: `git diff --stat`

```
 src/main/java/io/github/tuantha8203/service/CartService.java  | 17 +++++++++++++++++
 src/main/java/io/github/tuantha8203/service/OrderService.java | 11 +++++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java          | 59 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 3 files changed, 87 insertions(+)
```

### Số liệu

| Chỉ số                        | Giá trị                                                                                                 |
|-------------------------------|---------------------------------------------------------------------------------------------------------|
| Số file                       | 3: 2 file code cũ sửa + 1 test                                                                          |
| Số dòng                       | +87 -0                                                                                                  |
| Code cũ phải sửa              | `CartService` +17, `OrderService` +11 (tổng +28)                                                        |
| Test                          | +59 (7 test mới)                                                                                        |
| Số chỗ phải sửa | 6: `CartService` 3 (cờ `freeShip`, hai nhánh `else if` mới, dòng phí ship), `OrderService` 3 (như trên) |
| Bug                           | 1: quên sửa một nơi thì `cart show` và `checkout` lệch nhau (tái hiện ở Ghi chú)                        |
| Rủi ro                        | Luật mã 2 bản; báo cáo không thấy tiền ship được miễn                                                   |

### Ghi chú

- **Quên sửa một nơi thì chỉ test e2e của đúng luồng đó mới bắt được.** Thử comment nhánh `FREESHIP` trong
  `OrderService` rồi chạy `mvn test`: `Tests run: 38, Failures: 1`, chỉ `freeShipCheckout` đỏ
  (`expected: <OK order 1 total=300000> but was: <OK order 1 total=330000>`), còn `freeShipCartShow` vẫn xanh. Khách xem
  giỏ thấy miễn phí ship, nhưng thanh toán vẫn bị tính 30.000đ (Shotgun Surgery, Duplicated Code).
- **Không xoá dòng nào, chỉ thêm, nhưng đó không phải Open/Closed.** Các dòng mới bị chèn vào giữa method cũ, ở hai nơi.
  Open/Closed là thêm code ở chỗ mới (class mới, file mới) mà không chạm vào method cũ (Switch Statements).
- **Mã giảm giá không thể chỉ là "một con số giảm trên subtotal".** Có loại giảm tiền hàng, có loại giảm phí ship, có
  loại cần xem từng dòng hàng. `type` là chuỗi, `value` và `maxDiscount` là số trơn, phải truyền cả khi vô nghĩa
  (Primitive Obsession).

## Sau refactor

Làm lại sau plan S2, trên nền đã có S1 (gom luật mã về một chỗ) và F3 (tính giá là hàm thuần).

| Chỉ số                                 | Bản thô                                                                              | Sau refactor                                                          |
|----------------------------------------|--------------------------------------------------------------------------------------|-----------------------------------------------------------------------|
| Số file                                | 3                                                                                    | 5: 2 class mới + `Coupon` + 2 test                                    |
| Số dòng code                           | +28, đều chèn vào code cũ                                                            | +30: 28 trong class mới, 2 trong code cũ                              |
| Số chỗ phải sửa trong code cũ          | 6                                                                                    | 1: `switch` trong `Coupon`                                            |
| Có phải sửa method cũ không            | Có: chèn vào giữa `showCart` và `checkout`                                           | Chỉ thêm 2 dòng vào `switch`; phần tính giá không sửa                 |
| Thêm loại mã thứ năm tốn bao nhiêu chỗ | 2 nhánh `if` (mỗi service một nhánh), thêm cả phần phí ship nếu mã tác động phí ship | 2 file: 1 class mới và 1 dòng trong `switch`                          |
| Bug / rủi ro                           | 1 (lệch `cart show` / `checkout` khi quên một nơi)                                   | 0; quên dòng trong `switch` thì mã giảm 0 đồng mà không báo lỗi (P1 đã sửa) |

**Sau P1** (`switch` chuyển từ `Coupon` sang `DiscountFactory`):

| Chỉ số                          | Trước P1                         | Sau P1                                    |
|---------------------------------|----------------------------------|-------------------------------------------|
| Thêm loại mã thứ năm phải chạm  | Class mới và `Coupon`            | Class mới và `DiscountFactory`            |
| Quên đăng ký hoặc gõ sai loại   | Nhận `OK`, mã giảm 0 đồng        | `ERROR INVALID_COUPON` khi tạo mã         |

Số file tăng và số dòng gần như bằng nhau. Cái được là số chỗ phải sửa trong code đang chạy đúng.
