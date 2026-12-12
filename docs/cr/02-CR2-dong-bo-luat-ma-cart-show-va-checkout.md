# CR2 — Đồng bộ luật áp mã giữa `cart show` và `checkout`

> **Nhánh:** `naive-cr` · **Nhật ký tổng:** [../nhat-ky-dau.md](../nhat-ky-dau.md) ·
> **Plan liên quan:** S1 (Single Responsibility), F3 (Hàm thuần), P8 (Specification)

## Yêu cầu

Khách phàn nàn: đã dùng mã SALE10 cho đơn trước, hôm nay xem giỏ với SALE10 vẫn thấy được giảm,
bấm thanh toán thì bị báo mã đã dùng.

Tái hiện:

```
coupon add SALE10 PERCENT 10 50000 2099-12-31 0 100
cart add alice SKU1 1
checkout alice SALE10          → OK order 1 total=165000
cart add alice SKU1 2
cart show alice SALE10         → subtotal=300000 discount=30000 ...   ← sai
checkout alice SALE10          → ERROR COUPON_ALREADY_USED
```

Mã hết lượt cũng bị tương tự: `cart show` vẫn cho giảm, `checkout` báo
`COUPON_USAGE_LIMIT_REACHED`.

**Yêu cầu:** cùng khách, cùng giỏ, cùng mã thì `cart show` và `checkout` phải cho cùng kết quả về
mã. `cart show` phải trả về:

- `ERROR COUPON_ALREADY_USED` nếu khách đã dùng mã đó;
- `ERROR COUPON_USAGE_LIMIT_REACHED` nếu mã đã hết lượt.

Thứ tự kiểm tra giống hệt `checkout`: `NOT_FOUND` → `EXPIRED` → `MIN_ORDER_NOT_MET` →
`ALREADY_USED` → `USAGE_LIMIT_REACHED`. Không đổi hành vi của `checkout`.

Test: nested class `Cr2CartShowMatchesCheckout` trong `MainE2ETest` (4 test):

| Test                               | Kiểm tra                                                                     |
|------------------------------------|------------------------------------------------------------------------------|
| `cartShowCouponAlreadyUsed`        | Bug khách phàn nàn                                                           |
| `cartShowCouponUsageLimitReached`  | Mã hết lượt                                                                  |
| `minOrderCheckedBeforeAlreadyUsed` | Thứ tự kiểm tra: chưa đủ tối thiểu thì báo `MIN_ORDER_NOT_MET` dù đã dùng mã |
| `otherCustomerCanStillUseCoupon`   | Không chặn nhầm khách khác                                                   |

Trước khi sửa code:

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

Hai test còn lại xanh sẵn vì code cũ đã đúng ở những chỗ đó.

## Vì sao có bug này

Không ai cố tình viết sai. Lúc làm tính năng 4 (`cart show` có mã) chưa có bảng `orders`, nên
chưa kiểm tra được "đã dùng" và "hết lượt". Tới tính năng 5 (`checkout`), hai luật đó được thêm
vào `OrderService`, và không ai quay lại thêm vào `CartService`. Không có gì trong code nhắc
rằng còn một nơi thứ hai cũng đang kiểm tra mã.

Luật áp mã có **hai bản sao**, và hai bản sao đã trôi lệch nhau. CR1 suýt gặp chuyện này (quên
sửa một nơi là lệch). CR2 là trường hợp nó **đã xảy ra thật**.

## Giải pháp mình nghĩ ra trước khi code

`cart show` đang sai vì không kiểm tra mã đã được khách đó dùng chưa; hiện nó chỉ kiểm tra mã có
tồn tại, còn hạn, đủ đơn tối thiểu.

Luật còn thiếu cần chạm vào `OrderRepository`, nên cách đơn giản nhất là làm giống `checkout`:
thêm `OrderRepository` vào `CartService` và thêm luật vào.

## Những gì giải pháp ban đầu bỏ sót

**a) Thiếu hai luật, không phải một.** Ngoài "khách này đã dùng mã chưa" (`ALREADY_USED`), còn
"mã còn lượt không" (`USAGE_LIMIT_REACHED`).

| Luật                         | `CartService.showCart` | `OrderService.checkout` |
|------------------------------|------------------------|-------------------------|
| `COUPON_NOT_FOUND`           | ✓                     | ✓                      |
| `COUPON_EXPIRED`             | ✓                     | ✓                      |
| `COUPON_MIN_ORDER_NOT_MET`   | ✓                     | ✓                      |
| `COUPON_ALREADY_USED`        | ✗                     | ✓                      |
| `COUPON_USAGE_LIMIT_REACHED` | ✗                     | ✓                      |

**b) Phải sửa `Main`.** Constructor của `CartService` đổi (thêm `OrderRepository`), nên chỗ lắp
ráp trong `Main` cũng phải đổi theo. Không sửa thì không compile.

**c) `CartService` phụ thuộc thêm `OrderRepository`.** Service giỏ hàng phải biết tới đơn hàng.
Constructor lên 4 tham số.

**d) Vá xong vẫn còn hai bản sao.** Hai bản giờ giống nhau, nhưng chỉ tới lần sửa tiếp theo.
Thêm luật thứ 6 (ví dụ "mã chỉ cho khách VIP") lại phải nhớ sửa hai nơi.

**e) Phần tính discount vẫn bị chép ở hai nơi.** CR2 chỉ đồng bộ phần kiểm tra luật; phần tính
tiền PERCENT / FIXED / FREESHIP / BUY2GET1 vẫn là hai bản riêng.

## Chỗ phải sửa (cách vá nhanh)

| File          | Sửa gì                                                                                                                                          |
|---------------|-------------------------------------------------------------------------------------------------------------------------------------------------|
| `CartService` | Import `OrderRepository`; thêm field; thêm tham số constructor; chép 2 khối kiểm tra từ `checkout` vào `showCart`, ngay sau `MIN_ORDER_NOT_MET` |
| `Main`        | Truyền thêm `orderRepository` khi tạo `CartService`                                                                                             |

## Hướng lâu dài (để dành cho giai đoạn 2)

Cho luật áp mã **một chỗ ở duy nhất**: chuyển toàn bộ phần "kiểm tra mã và tính giảm giá" vào
một chỗ dùng chung, cả `showCart` và `checkout` cùng gọi. Thêm luật mới chỉ sửa một nơi, hai nơi
không thể lệch nhau. Đây là nội dung của S1, F3, và P8 (mỗi luật là một Specification ghép được).

Trên `naive-cr` không làm cách này, vì nó chính là refactor.

## Kết quả trên bản thô

**`git show --stat` của commit `80fc41a` (`cr2: cart show checks coupon usage like checkout`):**

```
 src/main/java/io/github/tuantha8203/Main.java                |  2 +-
 src/main/java/io/github/tuantha8203/service/CartService.java | 12 +++++++++++-
 src/test/java/io/github/tuantha8203/MainE2ETest.java         | 42 ++++++++++++++++++++++++++++++++++++++++++
 3 files changed, 54 insertions(+), 2 deletions(-)
```

| Chỉ số               | Giá trị                                                                                              |
|----------------------|------------------------------------------------------------------------------------------------------|
| Số file sửa          | 3 — 2 file code (`CartService`, `Main`), 1 file test                                                 |
| Số chỗ phải sửa      | 5 — `CartService` 4 chỗ (import, field, constructor, 2 khối kiểm tra); `Main` 1 chỗ                  |
| Dòng code thêm / xoá | 12 / 2 (dòng bị xoá là constructor cũ và dòng tạo `CartService` cũ trong `Main`)                     |
| Bug sinh ra khi sửa  | 0 — quên sửa `Main` thì compiler báo ngay                                                            |
| Rủi ro còn lại       | Luật áp mã và phần tính discount vẫn có 2 bản sao                                                    |
| Smell                | Duplicated Code, Shotgun Surgery, Inappropriate Intimacy (`CartService` phụ thuộc `OrderRepository`) |

Sau khi sửa: `Tests run: 42, Failures: 0, Errors: 0`.

**Ghi chú:**

- CR2 là bug sinh ra từ chính Duplicated Code: luật được chép ra hai nơi ở hai thời điểm khác
  nhau, rồi chỉ một nơi được cập nhật.
- Sửa kiểu vá nhanh làm hai bản sao giống nhau trở lại, nhưng không ngăn chúng lệch lần nữa.
  Số bản sao không giảm.
- Mỗi lần một service cần thêm dữ liệu là constructor phình thêm và `Main` phải sửa theo (đã gặp ở tính năng 4, giờ gặp
  lại).
- Bài học quy trình: lần đầu dán đè cả file `CartService` làm mất comment tự viết. Phải reset
  commit rồi làm lại. Với file đã từng sửa, chỉ thêm đúng đoạn cần thêm.

## Sau refactor (điền ở giai đoạn 2)

| Chỉ số                    | Giá trị |
|---------------------------|---------|
| Số file sửa / thêm        |         |
| Số chỗ phải sửa           |         |
| Có phải sửa code cũ không |         |
| Bug / rủi ro              |         |

**Ghi chú:**