# CR13: Đổi giá hàng loạt và hoàn tác

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** Command, Memento

## Yêu cầu

Marketing chạy khuyến mãi theo đợt: giảm giá nhiều sản phẩm cùng lúc, hết đợt thì trả về giá cũ. Họ cần **hoàn tác**
(undo) và **làm lại** (redo), giống Ctrl+Z / Ctrl+Y.

### 1. Lệnh đổi giá

| Lệnh                                   | Kết quả                               | Nghĩa                          |
|----------------------------------------|---------------------------------------|--------------------------------|
| `price set <sku> <giá>`                | `OK price <sku> <giá>`                | Đặt giá cho một SKU            |
| `price discount <%> <sku1> <sku2> ...` | `OK price discount <%>% <n> products` | Giảm `%` cho nhiều SKU một lần |
| `price discount <%> all`               | `OK price discount <%>% <n> products` | Giảm `%` cho mọi sản phẩm      |

- Giá sau khi giảm = `giá × (100 − %) / 100`, làm tròn xuống.
- `%` từ 1 đến 90, nếu không thì `ERROR INVALID_PERCENT`. Giá đặt phải > 0, nếu không thì `ERROR INVALID_PRICE`.
- **Cả lô hoặc không gì cả:** có SKU không tồn tại thì `ERROR PRODUCT_NOT_FOUND`, không SKU nào bị đổi.

### 2. Hoàn tác và làm lại

| Lệnh         | Kết quả                                         |
|--------------|-------------------------------------------------|
| `price undo` | `OK undo <mô tả>`, hoặc `ERROR NOTHING_TO_UNDO` |
| `price redo` | `OK redo <mô tả>`, hoặc `ERROR NOTHING_TO_REDO` |

- `<mô tả>` là `set <sku> <giá>` hoặc `discount <%>% <n> products`.
- Hoàn tác nhiều bước, thao tác mới nhất được hoàn tác trước.
- Một lệnh `price discount` nhiều SKU là **một bước**.
- Hoàn tác trả về **đúng giá cũ**, kể cả khi phép giảm đã làm tròn.
- Có thao tác đổi giá mới sau khi undo thì danh sách redo bị xoá.
- Lịch sử chỉ tồn tại trong lần chạy hiện tại.

### 3. Ảnh hưởng tới phần khác

- Đơn đã đặt giữ giá lúc đặt (`order_lines.unit_price` không đổi).
- Giỏ hàng tính theo giá hiện tại.
- Cache sản phẩm (CR8) thấy giá mới ngay sau khi đổi, undo, redo.

### Ví dụ

| Bước | Lệnh                     | Kết quả                            | Giá SKU1 / SKU2   |
|------|--------------------------|------------------------------------|-------------------|
| 0    | —                        | —                                  | 150.000 / 400.000 |
| 1    | `price set SKU1 120000`  | `OK price SKU1 120000`             | 120.000 / 400.000 |
| 2    | `price discount 10 all`  | `OK price discount 10% 2 products` | 108.000 / 360.000 |
| 3    | `price undo`             | `OK undo discount 10% 2 products`  | 120.000 / 400.000 |
| 4    | `price undo`             | `OK undo set SKU1 120000`          | 150.000 / 400.000 |
| 5    | `price undo`             | `ERROR NOTHING_TO_UNDO`            | 150.000 / 400.000 |
| 6    | `price redo`             | `OK redo set SKU1 120000`          | 120.000 / 400.000 |
| 7    | `price discount 50 SKU2` | `OK price discount 50% 1 products` | 120.000 / 200.000 |
| 8    | `price redo`             | `ERROR NOTHING_TO_REDO`            | 120.000 / 200.000 |

### Test

| Test                                         | Kiểm tra                                                                              |
|----------------------------------------------|---------------------------------------------------------------------------------------|
| `setPrice`                                   | `product show` ra giá mới                                                             |
| `setPriceUnknownProduct` / `setPriceInvalid` | `PRODUCT_NOT_FOUND` / giá 0 → `INVALID_PRICE`                                         |
| `discountSeveral`                            | 10% cho SKU1, SKU2 → 135.000 và 360.000                                               |
| `discountAll`                                | `all` → mọi sản phẩm đều giảm                                                         |
| `discountIsAllOrNothing`                     | `SKU1 NOPE` → `PRODUCT_NOT_FOUND`, SKU1 giữ giá cũ, lịch sử trống                     |
| `discountInvalidPercent`                     | 0% và 95% → `INVALID_PERCENT`                                                         |
| `undoRestoresExactPrice`                     | 99.999 → giảm 10% → 89.999 → undo → đúng 99.999                                       |
| `undoSeveralSteps`                           | Bảng ví dụ bước 1 → 5                                                                 |
| `undoWholeBatch`                             | Lô 2 SKU, undo một lần → cả 2 về giá cũ                                               |
| `redoAfterUndo`                              | Bảng ví dụ bước 6                                                                     |
| `newChangeClearsRedo`                        | Bảng ví dụ bước 7 → 8                                                                 |
| `undoDoesNotTouchOrders`                     | Giảm giá → checkout → undo → kho giữ số sau khi bán, JSON vẫn ghi `unitPrice` lúc đặt |
| `cartUsesCurrentPrice`                       | `cart add` trước khi giảm, `cart show` sau khi giảm → giá mới                         |
| `cacheSeesNewPrice`                          | `product show` (vào cache) → đổi giá → giá mới; undo → giá cũ; redo → giá mới         |

## Phân tích

### Lưu gì để hoàn tác

| Cách                                               | Vấn đề                                                                                                                                 |
|----------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------------|
| Tính ngược: undo "giảm 10%" bằng cách chia cho 0,9 | Phép giảm đã làm tròn xuống, nên mất thông tin. 99.999 × 0,9 = 89.999,1 → 89.999. Ngược lại 89.999 / 0,9 = 99.998,9 → không ra 99.999. |
| **Lưu lại giá cũ của từng SKU** trước khi đổi      | Tốn bộ nhớ theo số SKU bị chạm, nhưng undo luôn ra đúng giá cũ                                                                         |

Chọn lưu giá cũ. Lưu luôn giá mới để redo không phải tính lại.

### Một "bước" trong lịch sử chứa gì

Mọi lệnh đổi giá, dù là `set` hay `discount`, một hay nhiều SKU, đều quy về: "trước đó các SKU này có giá này, sau đó có
giá kia". Một bước gồm:

- `description`: chuỗi để in ra khi undo / redo.
- `before`: SKU → giá trước.
- `after`: SKU → giá sau.

Undo = ghi `before`. Redo = ghi `after`. Không cần biết bước đó là `set` hay `discount`.

### Hoàn tác nhiều bước và làm lại

Hai ngăn xếp (stack):

| Lệnh         | `undoStack`                         | `redoStack`                        |
|--------------|-------------------------------------|------------------------------------|
| Thao tác mới | Đẩy bước vào                        | **Xoá hết**                        |
| Undo         | Lấy bước trên cùng ra, ghi `before` | Đẩy bước đó vào                    |
| Redo         | Đẩy bước đó vào                     | Lấy bước trên cùng ra, ghi `after` |

### "Cả lô hoặc không gì cả"

- **Kiểm tra mọi SKU trước rồi mới ghi:** SKU sai thì dừng trước khi ghi bất cứ gì. Nhờ cache (CR8), đọc lại sản phẩm
  không tốn thêm truy vấn.
- **Ghi cả lô trong một transaction:** nếu database lỗi giữa chừng (ví dụ ở SKU thứ 3 trong 5), 2 SKU đầu tự lùi lại.
  Không có transaction thì có thể có lô "nửa giảm nửa không", và undo bước đó sẽ ghi đè giá cũ lên cả những SKU chưa kịp
  đổi.

Làm cả hai. Đây là lần đầu dự án dùng transaction, gói trong một hàm `ProductRepository.updatePrices`.

### Cache (CR8)

`updatePrices` là **hàm ghi thứ năm** của `ProductRepository` phải nhớ xoá cache (sau `insert`, `reduceStock`,
`increaseStock`, `updateMaxPerOrder`). Hàm đọc mới `findAllSkus` (cho `all`) cũng phải nhớ tăng bộ đếm truy vấn của CR8.

### Lịch sử đặt ở đâu

- **Trong `ProductService`:** không phải nối dây gì thêm, nhưng `ProductService` phải ôm thêm việc giữ lịch sử.
- **Class mới `PriceService`:** giữ hai stack và mọi lệnh đổi giá. Phải tạo trong `Main` và truyền vào `ShopController`,
  nên constructor `ShopController` lên **10 tham số**.

Chọn `PriceService`: lịch sử undo là một việc riêng, không phải "thêm / xem sản phẩm".

### Nếu muốn undo cả các thao tác khác

Một bước hiện chỉ biết **giá**. Muốn undo `customer block` hay `product limit` thì:

- Hoặc mỗi loại một bộ stack riêng: mất thứ tự chung, vì undo không còn là "cái mới nhất trước".
- Hoặc bước có thêm field "loại" và các field riêng cho từng loại, rồi undo / redo là chuỗi `if (loại == ...)`.

Cả hai đều phải sửa `PriceService` và mọi chỗ undo / redo mỗi khi có loại thao tác mới.

## Giải pháp đề xuất

### `ProductRepository`

- `updatePrices(Map<String, Long> prices)`: một connection, `setAutoCommit(false)`, `UPDATE` từng SKU theo batch,
  `commit`; lỗi thì `rollback`. Xong thì xoá cache của các SKU đó.
- `findAllSkus()`: mọi SKU, sắp theo SKU. Tăng bộ đếm truy vấn.

### `PriceService` (class mới)

- `record PriceStep(String description, Map<String, Long> before, Map<String, Long> after)`, private.
- Hai `ArrayDeque<PriceStep>`: `undoStack`, `redoStack`.
- `setPrice(sku, price)`: kiểm tra giá > 0, SKU tồn tại → tạo bước → ghi `after` → đẩy vào `undoStack`, xoá `redoStack`.
- `discount(percent, skus)`: kiểm tra `%` → kiểm tra **mọi** SKU tồn tại → tính giá mới → tạo bước → ghi → đẩy, xoá
  redo. `skus` là `["all"]` thì lấy `findAllSkus()`.
- `undo()`, `redo()`: xem bước trên cùng, ghi `before` / `after`, ghi xong mới chuyển bước sang stack kia. Trả về
  `description`.

### `ShopController`, `Main`

- `ShopController`: nhận `PriceService`, thêm nhánh `price set`, `price discount`, `price undo`, `price redo`.
- `Main`: tạo `PriceService`, truyền vào `ShopController`.

## Chỗ phải sửa

| File                                | Việc                                                   |
|-------------------------------------|--------------------------------------------------------|
| `service/PriceService.java` (mới)   | Lệnh đổi giá, hai stack undo / redo                    |
| `repository/ProductRepository.java` | `updatePrices` (transaction, xoá cache), `findAllSkus` |
| `controller/ShopController.java`    | Field + constructor; 4 nhánh `price`                   |
| `Main.java`                         | Tạo `PriceService`, truyền vào `ShopController`        |
| `MainE2ETest.java`                  | Nested class CR13                                      |

## Cái giá còn lại

- **Undo chỉ biết về giá.** Mở rộng sang thao tác khác phải thêm "loại bước" và chuỗi `if`, hoặc tách stack và mất thứ
  tự chung.
- **Hàm ghi thứ năm phải nhớ xoá cache**, hàm đọc mới phải nhớ tăng bộ đếm. Danh sách "phải nhớ" của `ProductRepository`
  tiếp tục dài thêm.
- **Lịch sử nằm trong bộ nhớ.** Khởi động lại là mất. Ai đổi giá bằng SQL tay rồi bấm undo trong chương trình thì giá
  tay bị ghi đè bằng giá cũ trong lịch sử.
- **Lịch sử không giới hạn.** Chạy lâu thì stack lớn dần.
- **Constructor `ShopController` lên 10 tham số.**
- **Transaction chỉ có ở một hàm.** Các luồng nhiều bước khác (`checkout`, `cancelOrder`) vẫn không có.

## Hướng lâu dài

- **Command:** mỗi thao tác là một object có `execute()` và `undo()`. Lịch sử là stack các `Command`. Thêm loại thao tác
  (khoá khách, đặt giới hạn) là thêm một class, `undo` / `redo` không cần biết loại.
- **Memento:** object giữ trạng thái trước của thứ bị đổi. `PriceStep.before` hiện chính là một memento viết tay cho
  riêng giá.
- **Transaction (db-lab):** gom `checkout` và `cancelOrder` vào transaction như `updatePrices`.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 167, Failures: 14, Errors: 0, Skipped: 0
```

14 trên 15 test CR13 đỏ, vì lệnh `price` chưa tồn tại. Test `undoWholeBatch` xanh ngay từ đầu: chưa có lệnh nào đổi được
giá, và test chỉ kiểm tra rằng giá **trở về** như cũ. Test này là lưới an toàn.

### Sau khi sửa code

```
[INFO] Tests run: 167, Failures: 0, Errors: 0, Skipped: 0
```

### `git --no-pager show --stat=200 --numstat HEAD`

```
commit cdc07c75a0e1748394979abf11df92ac9653e34d (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 22:30:54 2026 +0700

    cr13: bulk price changes with undo and redo

2       1       src/main/java/io/github/tuantha8203/Main.java
40      1       src/main/java/io/github/tuantha8203/controller/ShopController.java
48      0       src/main/java/io/github/tuantha8203/repository/ProductRepository.java
97      0       src/main/java/io/github/tuantha8203/service/PriceService.java
144     0       src/test/java/io/github/tuantha8203/MainE2ETest.java
 src/main/java/io/github/tuantha8203/Main.java                         |   3 ++-
 src/main/java/io/github/tuantha8203/controller/ShopController.java    |  41 ++++++++++++++++++++++++++++++++++-
 src/main/java/io/github/tuantha8203/repository/ProductRepository.java |  48 +++++++++++++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/PriceService.java         |  97 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                  | 144 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 5 files changed, 331 insertions(+), 2 deletions(-)
```

### Số liệu

| Chỉ số                        | Giá trị                                                                                                                                                                         |
|-------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                       | 5: 3 file code cũ sửa + 1 file mới (`PriceService`) + 1 test                                                                                                                    |
| Số dòng                       | +331 -2                                                                                                                                                                         |
| Code cũ phải sửa              | `ProductRepository` +48, `ShopController` +40 -1, `Main` +2 -1 (tổng +90 -2)                                                                                                    |
| File mới                      | `PriceService` +97                                                                                                                                                              |
| Test                          | +144 (15 test). Không test cũ nào phải sửa.                                                                                                                                     |
| Số chỗ phải sửa trong code cũ | 6: `ProductRepository` 2 (`updatePrices`, `findAllSkus`), `ShopController` 2 (field + constructor, 4 nhánh `price`), `Main` 2 (tạo `PriceService`, truyền vào `ShopController`) |
| Bug                           | 0                                                                                                                                                                               |
| Rủi ro                        | Undo chỉ biết giá; lịch sử trong bộ nhớ; hàm ghi thứ năm phải nhớ xoá cache                                                                                                     |

### Ghi chú

- **Undo "rẻ" vì mọi thao tác đổi giá có cùng hình dạng.** `set` và `discount` đều quy về "giá trước / giá sau của các
  SKU", nên một `record` và hai stack là đủ, không cần biết loại thao tác. Cái giá sẽ lộ ra ngay khi muốn undo một thao
  tác có hình dạng khác (`customer block`, `product limit`).
- **Phải lưu giá cũ, không tính ngược được.** Test `undoRestoresExactPrice` chứng minh: 99.999 giảm 10% ra 89.999 (đã
  làm tròn), chia ngược cho 0,9 không ra 99.999.
- **Bước chỉ lưu giá, không lưu cả sản phẩm.** Nếu lưu nguyên `Product` rồi undo bằng cách ghi lại cả object, thì kho
  cũng bị trả về số trước khi bán. Test `undoDoesNotTouchOrders` canh đúng chỗ này: undo xong, giá về 150.000 nhưng kho
  vẫn là 8.
- **Lần đầu dùng transaction** trong dự án, nhưng chỉ cho một hàm repository. `checkout` và `cancelOrder`, nơi rủi ro
  "nửa chừng" lớn hơn nhiều (CR6, CR7), vẫn chưa có.
- **`ShopController` tiếp tục phình to:** thêm 4 nhánh `if`, constructor lên 10 tham số, khối
  `try { ... } catch (RuntimeException e) { return "ERROR " + e.getMessage(); }` lặp thêm 4 lần (Large Class, Long
  Parameter List, Switch Statements, Duplicated Code).
- **Danh sách "phải tự nhớ" của `ProductRepository`:** 5 hàm ghi xoá cache, 2 hàm đọc danh sách tăng bộ đếm truy vấn.

## Sau refactor

Làm lại ở plan P13. Số liệu tính sau bước dọn đường (tách `ShopController` thành các nhóm lệnh), và gồm cả phần làm bù key
`"shippingMethod"` của CR10.

| Chỉ số                                                | Bản thô                                                                                                                       | Sau refactor                                                                                              |
|-------------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------|
| Số file                                               | 5                                                                                                                             | 14: 8 code cũ + 3 class mới + 3 test                                                                      |
| Số dòng                                               | +331 -2 (code cũ +90 -2)                                                                                                      | +488 -12 (code cũ +82 -2)                                                                                 |
| Số chỗ phải sửa trong code cũ                         | 6                                                                                                                             | 16 đoạn `git diff -U0`: hai hàm mới của `ProductRepository` phải có mặt ở JDBC và hai lớp bọc              |
| Undo được những loại thao tác nào                     | Chỉ đổi giá                                                                                                                   | Mới dùng cho đổi giá, nhưng `UndoHistory` nhận thao tác bất kỳ                                            |
| Thêm loại thao tác có undo tốn bao nhiêu chỗ          | Thêm "loại bước" + field riêng vào `PriceStep`; thêm nhánh `if` vào `undo`, `redo`; hoặc tách stack riêng và mất thứ tự chung | Một `new Step(mô tả, làm, bỏ)` ở service có thao tác đó, và đưa `UndoHistory` vào service đó; lịch sử không đổi |
| Số hàm ghi của `ProductRepository` phải nhớ xoá cache | 5                                                                                                                             | 5, nhưng gom trong `CachingProductRepository`; thêm hàm mà quên lớp bọc thì không biên dịch được          |
| Bug / rủi ro                                          | 0 bug; undo chỉ biết giá; lịch sử trong bộ nhớ                                                                                | 0 bug; lịch sử trong bộ nhớ, không giới hạn                                                               |

Khác với bản thô: `price discount 10` mà không có SKU nào thì báo lỗi, không ghi bước rỗng vào lịch sử.
