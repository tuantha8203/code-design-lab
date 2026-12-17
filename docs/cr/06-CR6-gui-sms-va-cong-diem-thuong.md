# CR6: Gửi SMS và cộng điểm thưởng sau checkout

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** P11 (Observer), S1 (Single Responsibility)

## Yêu cầu

Sau khi checkout thành công, cửa hàng muốn:

1. Gửi thêm **SMS** xác nhận đơn, ngoài email đang có.
2. Cộng **điểm thưởng** cho khách: cứ 10.000đ của `total` thì được 1 điểm.

### Luật

| # | Luật                                                                                                                         |
|---|------------------------------------------------------------------------------------------------------------------------------|
| 1 | Điểm = `total / 10000`, làm tròn xuống. `total` là số tiền cuối cùng khách trả (đã trừ giảm giá, đã cộng phí ship).          |
| 2 | Chỉ cộng điểm khi thanh toán thành công. Thanh toán thất bại thì không cộng.                                                 |
| 3 | Điểm cộng dồn qua các đơn.                                                                                                   |
| 4 | Khách chưa từng mua thì có 0 điểm (không báo lỗi).                                                                           |
| 5 | Gửi email hoặc SMS lỗi **không được làm hỏng đơn**: đơn vẫn `PAID`, vẫn cộng điểm, `checkout` vẫn trả `OK`. Lỗi chỉ ghi log. |
| 6 | Lệnh mới: `sms set ok\|fail` (giả lập cổng SMS) và `points show <customer>`.                                                 |

### Ví dụ

| Tình huống                                 | `total` | Điểm cộng | Tổng điểm           |
|--------------------------------------------|---------|-----------|---------------------|
| alice mua 2 × SKU1 (150.000) + ship 30.000 | 330.000 | 33        | 33                  |
| alice mua thêm 1 × SKU1 + ship 30.000      | 180.000 | 18        | 51                  |
| bob chưa mua lần nào                       | —       | —         | 0                   |
| SMS lỗi, bob mua 1 × SKU1                  | 180.000 | 18        | 18 (đơn vẫn `PAID`) |
| Thanh toán lỗi, carol mua 1 × SKU1         | —       | 0         | 0                   |

### Test

| Test                          | Kiểm tra                                                       |
|-------------------------------|----------------------------------------------------------------|
| `pointsAfterCheckout`         | Checkout 330.000 → `points alice 33`                           |
| `pointsAccumulate`            | Hai đơn 330.000 + 180.000 → `points alice 51`                  |
| `pointsUnknownCustomer`       | Khách chưa mua → `points bob 0`                                |
| `smsFailDoesNotBreakCheckout` | `sms set fail` → checkout vẫn `OK`, đơn `PAID`, vẫn có 18 điểm |
| `paymentFailGivesNoPoints`    | `payment set fail` → `ERROR PAYMENT_FAILED`, 0 điểm            |

## Phân tích

### Trước CR6, email đã là một quả mìn

Trong `checkout`, email được gửi **sau** khi đã trừ tiền, lưu đơn, trừ kho, xoá giỏ. Nếu `emailService` ném exception
thì:

- Tiền đã trừ, đơn đã lưu `PAID`, kho đã giảm.
- Nhưng exception bay ra khỏi `checkout`, người dùng nhận `ERROR ...`.
- Người dùng tưởng đơn hỏng, đặt lại lần nữa → **bị trừ tiền hai lần**.

Thêm SMS theo đúng kiểu cũ (gọi thẳng, không bắt lỗi) sẽ nhân đôi rủi ro này.

### Chưa có chỗ lưu điểm

Hệ thống chưa có bảng khách hàng. Khách chỉ là một chuỗi `customer` nằm trong `orders` và `cart_items`. Điểm cần một
bảng mới.

### Mức quan trọng của từng việc sau thanh toán

| Việc                       | Mức                              | Lỗi thì sao                         |
|----------------------------|----------------------------------|-------------------------------------|
| Trừ tiền, lưu đơn, trừ kho | Bắt buộc                         | Lỗi thì đơn không được tồn tại      |
| Cộng điểm                  | Quan trọng (là "tiền" của khách) | Lỗi thì phải biết, không được nuốt  |
| Gửi email, SMS             | Phụ                              | Lỗi thì ghi log, đơn vẫn thành công |

## Giải pháp đề xuất

- Thêm bảng `customers(name, points)` (migration `V7`), model `Customer`, `CustomerRepository` với `addPoints` dùng
  `INSERT ... ON CONFLICT DO UPDATE` để cộng dồn (khách chưa có dòng thì tự tạo).
- Thêm `CustomerService.getPoints` (không có dòng → 0).
- Thêm `SmsService` có chế độ `ok` / `fail` để giả lập cổng SMS lỗi.
- Thứ tự cuối `checkout`: **lưu đơn → cộng điểm → email → SMS**.
    - Cộng điểm **không** bọc `try / catch`, vì đây là dữ liệu, lỗi phải lộ ra.
    - Email và SMS **mỗi cái một** `try / catch` riêng, để email lỗi không chặn SMS và ngược lại. Lỗi ghi ra
      `System.err` với tiền tố `[LOG]`.
- Thêm 2 lệnh `sms set` và `points show` vào `ShopController`, nối dây trong `Main`.

## Chỗ phải sửa

| File                                       | Việc                                                                                           |
|--------------------------------------------|------------------------------------------------------------------------------------------------|
| `V7__create_customers.sql` (mới)           | Tạo bảng `customers`                                                                           |
| `model/Customer.java` (mới)                | Model khách hàng                                                                               |
| `repository/CustomerRepository.java` (mới) | `findByName`, `addPoints`                                                                      |
| `service/CustomerService.java` (mới)       | `getPoints`                                                                                    |
| `service/SmsService.java` (mới)            | Gửi SMS, chế độ `ok` / `fail`                                                                  |
| `service/OrderService.java`                | Import, 2 field, constructor thêm 2 tham số, cuối `checkout`: cộng điểm + 2 khối `try / catch` |
| `controller/ShopController.java`           | Import, 2 field, constructor thêm 2 tham số, 2 nhánh lệnh mới                                  |
| `Main.java`                                | Tạo 3 object mới, truyền vào `OrderService` và `ShopController`                                |
| `MainE2ETest.java`                         | Nested class `Cr6NotificationsAndPoints` (5 test)                                              |

## Cái giá còn lại

- **Đơn và điểm không cùng transaction.** Nếu `addPoints` lỗi DB thì đơn đã `PAID` nhưng `checkout` ném lỗi, quay lại
  đúng rủi ro "người dùng tưởng hỏng, đặt lại".
- **Email / SMS lỗi là mất luôn.** Chỉ có một dòng log, không gửi lại.
- **`checkout` dài thêm.** Sau thanh toán giờ có 4 việc phụ (xoá giỏ, cộng điểm, email, SMS), mỗi việc là một lý do để
  sửa `checkout`.
- **Constructor phình ra.** `OrderService` và `ShopController` đều có 8 tham số.
- **Hai khối `try / catch` giống hệt nhau**, chỉ khác tên kênh.
- **Thêm kênh thứ tư** (Zalo, push...) phải: tạo class mới, sửa `OrderService` (field, constructor, thêm một khối
  `try / catch` trong `checkout`), sửa `Main`, và sửa `ShopController` nếu cần lệnh cấu hình.

## Hướng lâu dài

- **P11 Observer:** `checkout` chỉ phát sự kiện "đơn đã thanh toán". Email, SMS, điểm thưởng là các listener. Thêm kênh
  mới = thêm một listener, không chạm `checkout`.
- **S1 Single Responsibility:** tách phần "việc sau thanh toán" ra khỏi `checkout`.
- **Transaction:** đơn, kho, điểm nằm chung một transaction (để dành cho db-lab).
- **Outbox:** ghi thông báo cần gửi vào bảng, gửi và gửi lại sau, không mất khi cổng SMS chết.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 72, Failures: 5, Errors: 0, Skipped: 0
```

Cả 5 test CR6 đều đỏ, vì `points show` và `sms set` chưa tồn tại (trả về `ERROR UNKNOWN_COMMAND`).

### Sau khi sửa code

```
[INFO] Tests run: 72, Failures: 0, Errors: 0, Skipped: 0
```

Trong log có dòng `[LOG] gửi SMS thất bại cho đơn #1: SMS_GATEWAY_DOWN` ở test `smsFailDoesNotBreakCheckout`: lỗi bị
bắt, đơn vẫn thành công.

### `git --no-pager show --stat HEAD`

```
commit b8919d839d477d75283276c3b52a604633ef2ef4 (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 13:48:14 2026 +0700

    cr6: send SMS and add loyalty points after checkout

 src/main/java/io/github/tuantha8203/Main.java                          |  7 +++++--
 src/main/java/io/github/tuantha8203/controller/ShopController.java     | 15 ++++++++++++++-
 src/main/java/io/github/tuantha8203/model/Customer.java                | 30 ++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/repository/CustomerRepository.java | 44 ++++++++++++++++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/CustomerService.java       | 21 +++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/OrderService.java          | 26 ++++++++++++++++++++------
 src/main/java/io/github/tuantha8203/service/SmsService.java            | 22 ++++++++++++++++++++++
 src/main/resources/db/migration/V7__create_customers.sql               |  4 ++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                   | 43 +++++++++++++++++++++++++++++++++++++++++++
 9 files changed, 203 insertions(+), 9 deletions(-)
```

### Số liệu

| Chỉ số                        | Giá trị                                                                                                                                                                                                          |
|-------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                       | 9: 3 file code cũ sửa + 4 file code mới + 1 migration + 1 test                                                                                                                                                   |
| Số dòng                       | +203 -9                                                                                                                                                                                                          |
| Code cũ phải sửa              | `OrderService` +20 -6, `ShopController` +14 -1, `Main` +5 -2 (tổng +39 -9)                                                                                                                                       |
| Code mới                      | `Customer` 30, `CustomerRepository` 44, `CustomerService` 21, `SmsService` 22 (tổng +117)                                                                                                                        |
| Migration                     | +4                                                                                                                                                                                                               |
| Test                          | +43                                                                                                                                                                                                              |
| Số chỗ phải sửa trong code cũ | 11: `OrderService` 4 (import, field, constructor, cuối `checkout`), `ShopController` 4 (import, field, constructor, 2 nhánh lệnh), `Main` 3 (tạo object, truyền vào `OrderService`, truyền vào `ShopController`) |
| Bug                           | 0                                                                                                                                                                                                                |
| Rủi ro                        | Đơn và điểm không cùng transaction; email / SMS lỗi là mất                                                                                                                                                       |

### Ghi chú

- Phần lớn dòng mới nằm ở **file mới** (+117). Code cũ chỉ +39 -9, nhưng rải ra 3 file và 11 chỗ. Đây vẫn là Shotgun
  Surgery, chỉ nhẹ hơn CR3.
- `OrderService` giờ thay đổi vì **4 lý do khác nhau**: luật mã giảm giá (CR1–CR3), cổng thanh toán (CR5 qua
  `PaymentService`), thông báo (CR6), điểm thưởng (CR6). Đây là Divergent Change.
- Hai khối `try / catch` cho email và SMS giống hệt nhau. Thêm kênh thứ tư sẽ là bản sao thứ ba.
- Thứ tự "lưu đơn → cộng điểm → thông báo" do lập trình viên nhớ và tự viết trong `checkout`. Không có gì trong code ép
  thứ tự đó.
- `EmailService` không có chế độ `fail`, nên khối `try / catch` của email chưa được test nào chạy tới nhánh lỗi.

## Sau refactor

| Chỉ số                             | Bản thô                                   | Sau refactor |
|------------------------------------|-------------------------------------------|--------------|
| Số file                            | 9                                         |              |
| Số dòng                            | +203 -9                                   |              |
| Số chỗ phải sửa trong code cũ      | 11                                        |              |
| Có phải sửa `checkout` không       | Có                                        |              |
| Thêm kênh thứ tư tốn bao nhiêu chỗ | 1 class mới + 3 file sửa (~7 chỗ)         |              |
| Bug / rủi ro                       | 0 bug; đơn và điểm không cùng transaction |              |