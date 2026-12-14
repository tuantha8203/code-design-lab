# CR4 — Unit test cho phần tính giá, không cần database

> **Nhánh:** `naive-cr` · **Nhật ký tổng:** [../nhat-ky-dau.md](../nhat-ky-dau.md) ·
> **Plan liên quan:** S5 (Dependency Inversion), F3 (Hàm thuần), P2 (Builder), S4 (Interface Segregation)

## Yêu cầu

Muốn kiểm tra một thay đổi nhỏ trong cách tính tiền thì phải chạy cả bộ e2e: bật Docker, dựng
PostgreSQL, migrate lại cho từng test, gần 10 giây. Lead yêu cầu:

> Viết **unit test** cho phần tính giá. Tắt Docker vẫn chạy xanh, chạy xong dưới 1 giây.

Các trường hợp phải kiểm tra:

| # | Trường hợp                               | Kết quả mong đợi                                         |
|---|------------------------------------------|----------------------------------------------------------|
| 1 | Giỏ 2 × SKU1 (150000), không mã          | `subtotal=300000 discount=0 shipping=30000 total=330000` |
| 2 | PERCENT 10%, trần 50000, subtotal 300000 | `discount=30000`                                         |
| 3 | PERCENT 20%, trần 50000, subtotal 300000 | `discount=50000` (chạm trần)                             |
| 4 | FIXED 500000, subtotal 300000            | `discount=300000` (không quá subtotal)                   |
| 5 | BUY2GET1, 7 × SKU1                       | `discount=300000`                                        |
| 6 | FREESHIP                                 | `shipping=0`                                             |
| 7 | SALE10 + SHIP300 (tối thiểu 300000)      | `COUPON_MIN_ORDER_NOT_MET`                               |
| 8 | Mã hết hạn hôm qua                       | `COUPON_EXPIRED`                                         |
| 9 | Mã hết hạn hôm nay                       | Vẫn hợp lệ                                               |

Ràng buộc:

- Không dùng PostgreSQL, kể cả database trong bộ nhớ (H2).
- Không thêm thư viện mock (Mockito...).
- Test ổn định mọi ngày: trường hợp 8, 9 không phụ thuộc ngày thật trên máy.
- Không đổi hành vi: 52 test e2e vẫn xanh.
- Được sửa code chính nếu bắt buộc, ghi lại sửa gì và vì sao. Không thêm interface.

## Giải pháp mình nghĩ ra trước khi code

Chưa nghĩ ra được giải pháp riêng. Nhìn vào code mà không biết bắt đầu từ đâu để gọi phần tính
giá mà không có database. Đây cũng là một dữ liệu: **code hiện tại khó test tới mức nghĩ ra cách
test đã là khó.**

Phần dưới đây là phân tích và giải pháp được đề xuất.

## Phân tích code hiện tại

**1. Phần tính giá nằm ở đâu, cần gì để gọi?**

Nằm trong `CartService.showCart` (và một bản sao trong `OrderService.checkout`). Muốn gọi
`showCart` phải có một `CartService`, mà constructor của nó cần 4 repository cụ thể:

```
CartService
├── CartRepository     ── cần Database
├── ProductRepository  ── cần Database
├── CouponRepository   ── cần Database
└── OrderRepository    ── cần Database
```

Repository nào cũng là class JDBC thật, mọi method đều mở connection tới PostgreSQL.

**2. Code "chạm ra ngoài" ở những chỗ nào?**

| Lời gọi                                                   | Đi đâu           |
|-----------------------------------------------------------|------------------|
| `cartRepository.findByCustomer`                           | Database         |
| `productRepository.findBySku` (gọi 1–2 lần mỗi dòng hàng) | Database         |
| `couponRepository.findByCode` (mỗi mã)                    | Database         |
| `orderRepository.countByCustomerAndCoupon` (mỗi mã)       | Database         |
| `orderRepository.countByCoupon` (mỗi mã)                  | Database         |
| `LocalDate.now()` (mỗi mã)                                | Đồng hồ hệ thống |

Phần tính toán thật (cộng tiền, phần trăm, trần, mua 2 tặng 1, so đơn tối thiểu) chỉ là phép
tính trên số. Nhưng nó bị trộn lẫn với 6 loại lời gọi ra ngoài, nên không gọi riêng được.

**3. Các cách đã cân nhắc**

| Cách                                                                    | Có làm được không                          | Cái giá                                                                                                                             |
|-------------------------------------------------------------------------|--------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------|
| H2 / database trong bộ nhớ                                              | Bị cấm                                     | Vẫn là test SQL, không phải test logic                                                                                              |
| Mockito                                                                 | Bị cấm                                     | Thêm thư viện; test vẫn phải biết `showCart` gọi method nào                                                                         |
| **Kế thừa repository thật rồi override method** (Subclass and Override) | Được, vì class và method đều không `final` | Phải biết chính xác `showCart` gọi những method nào; `super(null)` cho `Database`; quên override là `NullPointerException` lúc chạy |
| Tách phần tính toán thành hàm thuần, nhận dữ liệu thường                | Được                                       | Chính là refactor (F3) — để dành cho giai đoạn 2                                                                                    |

**4. `LocalDate.now()`**

Gọi thẳng trong `showCart`, test không thay được. Không sửa code chính thì trường hợp 9 chỉ chạy
được bằng cách tạo mã có hạn là "ngày thật hôm nay", và vẫn có thể đỏ nếu chạy đúng lúc nửa đêm.

## Giải pháp chọn cho bản thô: Subclass and Override

Kỹ thuật trong "Working Effectively with Legacy Code" (Michael Feathers): tạo một chỗ có thể
thay thế (*seam*) mà không thêm interface.

1. **Code chính:** trong `CartService`, thay 2 lời gọi `LocalDate.now()` bằng method
   `protected LocalDate today()`. Hành vi không đổi.
2. **Test:** file mới `CartServicePricingTest`, chứa:
    - 4 class giả kế thừa 4 repository thật, gọi `super(null)`, override đúng 5 method mà
      `showCart` dùng, đọc dữ liệu từ `Map` / `List` trong bộ nhớ;
    - `CartServiceAtFixedDate` kế thừa `CartService`, override `today()` trả về 15/06/2026;
    - 9 test cho 9 trường hợp.

## Chỗ phải sửa

| File                                      | Sửa gì                                                   |
|-------------------------------------------|----------------------------------------------------------|
| `CartService` (code chính)                | Thêm method `today()`; thay 2 lời gọi `LocalDate.now()`  |
| `CartServicePricingTest` (test, file mới) | 4 repository giả, `CartService` với ngày cố định, 9 test |

Không đụng `OrderService`, `Main`, controller, database.

## Kết quả trên bản thô

**`git show --stat` của commit `f9a71e1` (`cr4: unit tests for cart pricing without database`):**

```
 src/main/java/io/github/tuantha8203/service/CartService.java            |   9 ++++---
 src/test/java/io/github/tuantha8203/service/CartServicePricingTest.java | 204 +++++++++++++++++++++++
 2 files changed, 210 insertions(+), 3 deletions(-)
```

**Chạy khi đã tắt Docker (`docker compose stop`):**

```
[INFO] Running io.github.tuantha8203.service.CartServicePricingTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.055 s
```

**Chạy toàn bộ khi bật lại Docker:** `Tests run: 61, Failures: 0, Errors: 0` (52 e2e + 9 unit).

| Chỉ số                           | Giá trị                                                                                                                                                                                                                                |
|----------------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file sửa / thêm               | 2 — 1 file code chính (`CartService`), 1 file test mới                                                                                                                                                                                 |
| Số chỗ phải sửa trong code chính | 3 — thêm method `today()`, đổi 2 lời gọi `LocalDate.now()`                                                                                                                                                                             |
| Dòng code thêm / xoá             | Code chính: 6 / 3. Test: 204 dòng, trong đó khoảng 90 dòng chỉ để chuẩn bị (5 class giả, hàm phụ)                                                                                                                                      |
| Số thứ phải làm giả              | 5 — 4 repository + 1 `CartService` con (tổng 6 method bị override)                                                                                                                                                                     |
| Thời gian chạy                   | Unit: 0,055 giây, không cần Docker. E2e: khoảng 8 giây, cần Docker. Nhanh hơn khoảng 145 lần                                                                                                                                           |
| Bug sinh ra khi sửa              | 0                                                                                                                                                                                                                                      |
| Rủi ro còn lại                   | Chỉ test bản sao ở `CartService`, bản sao ở `OrderService.checkout` không có unit test; repository giả quên override → `NullPointerException` lúc chạy                                                                                 |
| Smell                            | Hidden Dependency (thời gian, database), Inappropriate Intimacy (test biết nội tạng `showCart`), Refused Bequest (class giả kế thừa JDBC chỉ để vô hiệu hoá), Primitive Obsession (`long[]`), Duplicated Code (bản sao chưa được test) |

**Ghi chú:**

- **Mục tiêu đạt được**, nhưng cái giá nằm ở chỗ khác: muốn kiểm tra vài phép tính trên số,
  phải dựng 5 class giả và hơn 90 dòng chuẩn bị.
- **Test bị trói vào cách cài đặt.** Test phải biết `showCart` gọi đúng 5 method nào. Đổi cách
  `showCart` lấy dữ liệu (ví dụ gộp 2 câu `count` làm 1) là test vỡ, dù kết quả tính tiền không
  đổi.
- **`super(null)` là một cú lừa:** kế thừa class JDBC thật chỉ để không dùng nó. Mọi method khác
  của repository vẫn còn đó, gọi nhầm là `NullPointerException`, không phải lỗi compile.
- **Unit test xanh, nhưng checkout không được bảo vệ.** Cùng logic có bản sao trong
  `OrderService.checkout`. Hai bản có thể lệch nhau (đã xảy ra ở CR2) mà 9 unit test này không
  bao giờ biết. Muốn test checkout phải làm giả thêm `PaymentService`, `EmailService` và các
  method ghi của repository.
- **Phải mở code chính ra sửa chỉ để test được thời gian** (`today()`). Thời gian là một đầu vào
  ẩn của phép tính giá.
- **Kết quả là `long[]`:** đọc `assertArrayEquals(new long[]{300000, 30000, 30000, 300000}, ...)`
  phải tự nhớ thứ tự subtotal / discount / shipping / total.

## Hướng lâu dài (để dành cho giai đoạn 2)

- **F3 — functional core, imperative shell:** tách phần tính giá thành hàm thuần nhận giỏ, giá,
  các mã, số lượt đã dùng, ngày hôm nay; trả về kết quả. Không I/O, test không cần làm giả gì.
- **S5 — Dependency Inversion:** service phụ thuộc interface nhỏ (`CouponStore`, `Clock`...),
  không phụ thuộc class JDBC cụ thể.
- **S4 — Interface Segregation:** phần tính giá chỉ cần vài method, không cần cả repository.
- **P2 — Builder:** dựng dữ liệu test ngắn gọn thay vì từng dòng `put` / `add`.

## Sau refactor (điền ở giai đoạn 2)

| Chỉ số                           | Giá trị |
|----------------------------------|---------|
| Số file sửa / thêm               |         |
| Số chỗ phải sửa trong code chính |         |
| Dòng chuẩn bị trong test         |         |
| Số thứ phải làm giả              |         |
| Có test được checkout không      |         |

**Ghi chú:**