# CR1 — Thêm mã FREESHIP và BUY2GET1

> **Nhánh:** `naive-cr` · **Nhật ký tổng:** [../nhat-ky-dau.md](../nhat-ky-dau.md) ·
> **Plan liên quan:** S2 (Open/Closed), P1 (Factory), F2 (Mở rộng theo kiểu hay theo thao tác)

## Yêu cầu

Thêm hai loại mã giảm giá mới, ngoài `PERCENT` và `FIXED`:

1. **`FREESHIP` — miễn phí ship:** áp mã thì phí ship từ 30000 về 0. Tiền hàng (`subtotal`) và
   `discount` giữ nguyên.
2. **`BUY2GET1` — mua 2 tặng 1:** với **từng sản phẩm** trong giỏ, cứ 3 cái thì 1 cái miễn phí.
   `discount = (số lượng / 3) * giá`, cộng lại cho mọi dòng.
    - 3 cái SKU1 (150000) → giảm 150000
    - 7 cái SKU1 → 2 cái miễn phí → giảm 300000
    - 2 cái SKU1 + 1 cái SKU2 → giảm 0 (không sản phẩm nào đủ 3 cái)

Ràng buộc:

- Lệnh `coupon add` giữ nguyên 7 tham số. Với hai loại mới, `value` và `maxDiscount` truyền `0`.
- Luật chung vẫn áp dụng: hạn dùng, đơn tối thiểu, mỗi khách một lần, giới hạn lượt.
- Phải đúng ở cả `cart show <khách> <mã>` lẫn `checkout <khách> <mã>`.

Test: nested class `Cr1NewCouponTypes` trong `MainE2ETest` (7 test). Trước khi sửa code:
`Tests run: 38, Failures: 5`. Hai test xanh sẵn là do may (code cũ kiểm tra đơn tối thiểu trước
khi xét loại mã, và loại mã lạ thì discount mặc định bằng 0).

## Giải pháp mình nghĩ ra trước khi code

Mã giảm giá được dùng ở 2 nơi là `showCart` và `checkout`. Thêm 2 loại mã thì phải sửa ở 2 nơi,
và thêm `if` cho mỗi loại mới.

Hai vấn đề nhận ra:

1. Phải sửa ở nhiều nơi.
2. Mỗi lần thêm loại mã mới lại thêm một `if`.

## Những gì giải pháp ban đầu bỏ sót

**a) `FREESHIP` không sửa được chỉ bằng cách thêm `if`.** Các nhánh cũ đều chỉ tính ra
`discount` (tiền giảm trên subtotal). `FREESHIP` đổi phí ship, mà phí ship là `30000` viết cứng **sau** khối `if`. Phải
thêm cờ `freeShip` và sửa dòng tính phí ship, ở cả hai nơi.
→ Bản thô ngầm hiểu "mã giảm giá = một con số trừ vào subtotal". Loại mã không khớp với giả định
đó thì phải phá cấu trúc cũ.

**b) `BUY2GET1` cần dữ liệu khác các loại cũ.** `PERCENT` / `FIXED` chỉ cần subtotal.
`BUY2GET1` cần từng dòng hàng (số lượng và giá). Giá đã bị dùng rồi bỏ đi trong vòng lặp tính
subtotal, nên phải lặp giỏ và gọi `findBySku` thêm lần nữa.

**c) Báo cáo không phản ánh mã FREESHIP.** `report discounts` cộng cột `discount`, mà FREESHIP
có `discount=0`. Báo cáo ghi `SHIP0 uses=1 discount=0`; admin không biết shop đã giảm bao nhiêu
tiền ship. Test không bắt được.

**d) Tham số vô nghĩa.** `value` và `maxDiscount` không có ý nghĩa với hai loại mới nhưng vẫn
bắt buộc truyền.

## Chỗ phải sửa

| Chỗ sửa                                 | `CartService.showCart` | `OrderService.checkout` |
|-----------------------------------------|------------------------|-------------------------|
| Thêm nhánh `FREESHIP` + cờ `freeShip`   | ✓                     | ✓                      |
| Thêm nhánh `BUY2GET1` + lặp giỏ lần nữa | ✓                     | ✓                      |
| Sửa dòng phí ship xét cờ                | ✓                     | ✓                      |

Không cần migration (cột `type` là `TEXT`), không sửa lệnh `coupon add`.

## Kết quả trên bản thô

**`git diff --stat` của commit `770bf87` (`cr1: freeship and buy2get1 coupons`):**

```
 src/main/java/io/github/tuantha8203/service/CartService.java  | 17 +++++++++++++++++
 src/main/java/io/github/tuantha8203/service/OrderService.java | 11 +++++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java          | 59 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 3 files changed, 87 insertions(+)
```

| Chỉ số               | Giá trị                                                                      |
|----------------------|------------------------------------------------------------------------------|
| Số file sửa          | 3 — 2 file code (`CartService`, `OrderService`), 1 file test                 |
| Số chỗ phải sửa      | 6 — mỗi service 3 chỗ: cờ `freeShip`, hai nhánh `else if` mới, dòng phí ship |
| Dòng code thêm / xoá | 28 / 0                                                                       |
| Bug / rủi ro         | 1 — quên sửa một nơi thì `cart show` và `checkout` cho kết quả khác nhau     |
| Smell                | Shotgun Surgery, Duplicated Code, Switch Statements, Primitive Obsession     |

**Thử nghiệm quên sửa một nơi:** comment nhánh `FREESHIP` trong `OrderService`, chạy `mvn test`:

```
[ERROR] Failures:
[ERROR]   MainE2ETest.freeShipCheckout expected: <OK order 1 total=300000> but was: <OK order 1 total=330000>
[ERROR] Tests run: 38, Failures: 1, Errors: 0, Skipped: 0
```

Chỉ `freeShipCheckout` đỏ, `freeShipCartShow` vẫn xanh. Khách xem giỏ thấy miễn phí ship, nhưng
thanh toán vẫn bị tính 30000. Không có gì trong code báo cho người sửa biết còn một nơi thứ hai
cần sửa; chỉ test e2e của đúng luồng đó mới bắt được.

**Ghi chú:**

- Không xoá dòng nào, chỉ thêm, nhưng đó **không phải** Open/Closed: các dòng mới bị chèn vào
  giữa method cũ, ở hai nơi. Open/Closed là thêm code ở chỗ mới (class mới, file mới) mà không
  chạm vào method cũ.
- Thiết kế tốt cho mã giảm giá không thể chỉ trả về "một con số giảm trên subtotal": có loại
  giảm tiền hàng, có loại giảm phí ship, có loại cần xem từng dòng hàng.

## Sau refactor (điền ở giai đoạn 2)

| Chỉ số                    | Giá trị |
|---------------------------|---------|
| Số file sửa / thêm        |         |
| Số chỗ phải sửa           |         |
| Có phải sửa code cũ không |         |
| Bug / rủi ro              |         |

**Ghi chú:**