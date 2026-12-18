# CR9: Xuất dữ liệu ra JSON

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** Strategy, Template Method, S1 (Single Responsibility)

## Yêu cầu

Bộ phận kế toán chuyển sang phần mềm mới, chỉ nhận **JSON**. `report export csv` không đủ, vì:

- CSV là bảng phẳng, không chứa được **dòng hàng** và **mã giảm giá** của từng đơn.
- CSV không có cột **trạng thái**. Từ CR7, đơn đã huỷ lẫn vào mà không phân biệt được.
- Tên khách có dấu phẩy hoặc dấu nháy thì CSV vỡ cột.

### 1. Lệnh mới `report export json`

Mảng JSON trên **một dòng**, không có khoảng trắng thừa. Mỗi đơn là một object, các key theo **đúng thứ tự**:

| Key              | Kiểu                      | Ví dụ                                              |
|------------------|---------------------------|----------------------------------------------------|
| `id`             | số                        | `1`                                                |
| `date`           | chuỗi                     | `"2026-12-17"`                                     |
| `customer`       | chuỗi                     | `"alice"`                                          |
| `status`         | chuỗi                     | `"PAID"`                                           |
| `subtotal`       | số                        | `300000`                                           |
| `discount`       | số                        | `30000`                                            |
| `shipping`       | số                        | `0`                                                |
| `total`          | số                        | `270000`                                           |
| `paymentGateway` | chuỗi                     | `"fakepay"`                                        |
| `coupons`        | mảng chuỗi, sắp theo mã   | `["SALE10","SHIP"]`                                |
| `lines`          | mảng object, sắp theo SKU | `[{"sku":"SKU1","quantity":2,"unitPrice":150000}]` |

- Đơn sắp theo `id` tăng dần.
- Không có đơn nào thì trả về `[]`. Đơn không dùng mã thì `"coupons":[]`.
- **Xuất cả đơn đã huỷ.** Đây là lịch sử đầy đủ, khác với các báo cáo ở CR7. `status` cho biết đơn nào đã huỷ.

### 2. CSV thêm cột `status`

Thêm vào **cuối** header, để phần mềm đang đọc CSV theo vị trí cột không bị lệch.

### 3. Escape đúng cho từng định dạng

| Định dạng | Luật                                                                          |
|-----------|-------------------------------------------------------------------------------|
| JSON      | Trong chuỗi, `"` thành `\"`, `\` thành `\\`                                   |
| CSV       | Ô có `,` hoặc `"` thì bọc trong `"..."`, và `"` bên trong nhân đôi thành `""` |

### 4. Ràng buộc

Không thêm thư viện JSON. Dependency giữ nguyên: JDK, driver PostgreSQL, Flyway, JUnit.

### Ví dụ

`report export json`, một đơn của alice dùng SALE10 + SHIP:

```
[{"id":1,"date":"2026-12-17","customer":"alice","status":"PAID","subtotal":300000,"discount":30000,"shipping":0,"total":270000,"paymentGateway":"fakepay","coupons":["SALE10","SHIP"],"lines":[{"sku":"SKU1","quantity":2,"unitPrice":150000}]}]
```

`report export csv`, cùng đơn đó:

```
order_id,date,customer,subtotal,discount,shipping,total,status
1,2026-12-17,alice,300000,30000,0,270000,PAID
```

Escape:

| Tên khách | JSON                | CSV      |
|-----------|---------------------|----------|
| `a"b`     | `"customer":"a\"b"` | `"a""b"` |
| `x,y`     | `"customer":"x,y"`  | `"x,y"`  |

### Test

| Test                          | Kiểm tra                                              |
|-------------------------------|-------------------------------------------------------|
| `exportJsonEmpty`             | Chưa có đơn → `[]`                                    |
| `exportJsonOneOrder`          | Một đơn không mã → đúng toàn bộ chuỗi, `"coupons":[]` |
| `exportJsonCouponsAndLines`   | 2 SKU, 2 mã → `coupons` và `lines` đúng thứ tự        |
| `exportJsonIncludesCancelled` | Đơn đã huỷ vẫn có, `"status":"CANCELLED"`             |
| `exportJsonEscapesQuote`      | Khách `a"b` → `"customer":"a\"b"`                     |
| `exportCsvHasStatus`          | Header có `status`, dòng có trạng thái, cả đơn huỷ    |
| `exportCsvEscapes`            | Khách `x,y` → `"x,y"`; khách `a"b` → `"a""b"`         |
| `exportCsv` (test cũ)         | Sửa header và các dòng cho có cột `status`            |

## Phân tích

### Xuất CSV và xuất JSON giống và khác nhau ở đâu

| Phần              | CSV                          | JSON                                  |
|-------------------|------------------------------|---------------------------------------|
| Lấy danh sách đơn | `findAll()`                  | `findAll()`                           |
| Duyệt từng đơn    | Có                           | Có                                    |
| Dữ liệu mỗi đơn   | Các cột của `orders`         | Các cột của `orders` + dòng hàng + mã |
| Cách viết ra      | Header, dấu phẩy, xuống dòng | Ngoặc, key, dấu phẩy giữa phần tử     |
| Escape            | Bọc `"..."`, nhân đôi `"`    | `\"`, `\\`                            |

Khung "lấy đơn → duyệt → viết từng đơn" giống nhau. Chỉ khác **cách viết** và **cách escape**.

### Lấy dòng hàng và mã cho từng đơn

- **Mỗi đơn 2 truy vấn** (`findLines(orderId)`, cộng một hàm lấy mã theo đơn): 100 đơn là `1 + 200` truy vấn. Đây là vấn
  đề N+1.
- **Lấy toàn bộ một lần:** 1 truy vấn đơn, 1 truy vấn tất cả dòng hàng (sắp theo `order_id, sku`), 1 truy vấn tất cả mã
  (sắp theo `order_id, coupon_code`). Sau đó gom theo `order_id` bằng `Map`. Luôn 3 truy vấn, dù bao nhiêu đơn.

Chọn lấy toàn bộ một lần.

### Thêm cột `status` vào CSV

Phần mềm đang đọc CSV có thể đọc theo **vị trí cột**: cột 7 là `total`. Chèn `status` vào giữa thì `total` bị đẩy sang
cột 8, phần mềm đó đọc sai mà không báo lỗi. Thêm vào **cuối** thì các cột cũ giữ nguyên vị trí. Dù vậy, header vẫn đổi,
nên test CSV cũ (và mọi nơi so sánh nguyên dòng header) phải sửa.

### Nếu thêm XML

Với cách viết thẳng trong `ReportService`: thêm hàm `exportXml` chép lại khung duyệt đơn, thêm hàm escape XML, thêm
nhánh lệnh trong `ShopController`. Khung duyệt sẽ có 3 bản, escape có 3 bản.

## Giải pháp đề xuất

### `OrderRepository`

- `findAllLines()`: mọi dòng hàng, `ORDER BY order_id, sku`.
- `findAllCouponCodes()`: mọi cặp `{order_id, coupon_code}`, `ORDER BY order_id, coupon_code`.

### `ReportService`

- `exportJson()`:
    1. `findAll()`, `findAllLines()`, `findAllCouponCodes()`: 3 truy vấn.
    2. Gom dòng hàng vào `Map<Long, List<OrderLine>>`, mã vào `Map<Long, List<String>>`.
    3. Duyệt đơn, viết từng object bằng `StringBuilder`. Phần tử nào không phải phần tử đầu thì thêm `,` phía trước.
- `exportCsv()`: thêm `,status` vào header và `status` vào cuối mỗi dòng. `customer` và `status` đi qua hàm escape CSV.
- 2 hàm private:
    - `json(String)`: trả chuỗi đã escape, bọc trong `"..."`.
    - `csv(String)`: có `,` hoặc `"` thì bọc `"..."` và nhân đôi `"`, không thì giữ nguyên.

### `ShopController`

Thêm nhánh `report export json`.

## Chỗ phải sửa

| File                              | Việc                                                      |
|-----------------------------------|-----------------------------------------------------------|
| `repository/OrderRepository.java` | Thêm `findAllLines`, `findAllCouponCodes`                 |
| `service/ReportService.java`      | Import; thêm `exportJson`, `json`, `csv`; sửa `exportCsv` |
| `controller/ShopController.java`  | Nhánh `report export json`                                |
| `MainE2ETest.java`                | Sửa test `exportCsv`; nested class `Cr9Export` (7 test)   |

## Cái giá còn lại

- **Khung duyệt đơn có 2 bản**, một trong `exportCsv`, một trong `exportJson`. Định dạng thứ ba là bản thứ ba.
- **`ReportService` làm 2 việc:** báo cáo (doanh thu, top sản phẩm, giảm giá, lọc đơn huỷ) và xuất dữ liệu (CSV, JSON,
  xuất cả đơn huỷ). Hai việc này có luật "đơn nào được tính" **ngược nhau**, mà nằm chung một class.
- **JSON viết tay bằng `StringBuilder`.** Dấu phẩy giữa phần tử, ngoặc đóng mở đều tự quản lý. Quên một dấu là JSON
  hỏng, và chỉ test so nguyên chuỗi mới phát hiện được.
- **Escape JSON chưa đủ.** Mới xử lý `"` và `\`. Ký tự điều khiển (`\n`, `\t`...) chưa xử lý. Hiện tên khách không chứa
  được các ký tự này vì lệnh tách theo dấu cách, nhưng khi có API (CR12) thì có thể.
- **Toàn bộ đơn nằm trong bộ nhớ** trước khi viết ra. Nhiều đơn thì tốn bộ nhớ, chưa có phân trang hay ghi dần.

## Hướng lâu dài

- **Strategy:** interface `OrderExporter` với `CsvExporter`, `JsonExporter`. Thêm XML là thêm một class, không sửa class
  cũ.
- **Template Method:** khung "lấy đơn → duyệt → viết đầu / từng đơn / cuối" viết một lần. Mỗi định dạng chỉ viết các
  bước khác nhau.
- **S1 (Single Responsibility):** tách `ExportService` khỏi `ReportService`. Luật "báo cáo bỏ đơn huỷ" và luật "xuất giữ
  đơn huỷ" mỗi luật nằm một nơi.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] Tests run: 105, Failures: 8, Errors: 0, Skipped: 0
```

8 test đỏ: 7 test CR9 (lệnh `report export json` chưa có, CSV chưa có cột `status`, chưa escape), cộng test `exportCsv`
cũ vừa đổi kỳ vọng sang header có `status`.

### Sau khi sửa code

```
[INFO] Tests run: 105, Failures: 0, Errors: 0, Skipped: 0
```

### Thống kê commit

Commit `e04fd43` (`cr9: export orders as JSON, add status and escaping to CSV`). Lệnh: `git --no-pager show --stat HEAD`

```
commit e04fd433e8d570b5d6c8843ce16936522e15dbd8 (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 14:37:14 2026 +0700

    cr9: export orders as JSON, add status and escaping to CSV

 src/main/java/io/github/tuantha8203/controller/ShopController.java  |   3 +++
 src/main/java/io/github/tuantha8203/repository/OrderRepository.java |  32 ++++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/ReportService.java      | 108 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++-------------
 src/test/java/io/github/tuantha8203/MainE2ETest.java                |  90 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++-
 4 files changed, 219 insertions(+), 14 deletions(-)
```

### Số liệu

| Chỉ số                              | Giá trị                                                                                                                                                      |
|-------------------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                             | 4: 3 file code cũ sửa + 1 test. Không có file mới, không có migration.                                                                                       |
| Số dòng                             | +219 -14                                                                                                                                                     |
| Code cũ phải sửa                    | `ReportService` +95 -13, `OrderRepository` +32, `ShopController` +3 (tổng +130 -13)                                                                          |
| Test                                | +89 -1 (7 test mới; 1 dòng của test `exportCsv` cũ phải sửa)                                                                                                 |
| Số chỗ phải sửa                     | 8: `ReportService` 5 (import, `exportCsv`, thêm `exportJson`, `json`, `csv`), `OrderRepository` 2 (`findAllLines`, `findAllCouponCodes`), `ShopController` 1 |
| Số câu truy vấn khi xuất JSON N đơn | 3 (không phụ thuộc N)                                                                                                                                        |
| Bug                                 | 0. Rủi ro "CSV không phân biệt đơn huỷ" của CR7 đã được xử lý.                                                                                               |
| Rủi ro                              | Khung duyệt đơn 2 bản; JSON viết tay; escape chưa xử lý ký tự điều khiển                                                                                     |

### Ghi chú

- **Ít chỗ sửa nhất kể từ CR5**, chỉ 8 chỗ và tất cả nằm ở tầng báo cáo. Lý do là xuất dữ liệu chỉ **đọc**, không đụng
  vào luồng `checkout` / `cancelOrder`.
- **Đổi định dạng thì làm hỏng người đang dùng.** Thêm 1 cột vào cuối CSV, dù cẩn thận không chèn vào giữa, vẫn làm test
  cũ đỏ vì header đổi. Ngoài đời, mọi phần mềm đang đọc CSV này cũng phải kiểm tra lại.
- **`ReportService` phình to** (+95 dòng) và giờ có 2 nhóm việc với luật ngược nhau: báo cáo thì bỏ đơn huỷ, xuất dữ
  liệu thì giữ đơn huỷ (Divergent Change).
- **Mẫu "nếu không phải phần tử đầu thì thêm dấu ngăn cách"** giờ xuất hiện 5 lần trong `ReportService`: `topProducts`,
  `discounts`, và 3 vòng lặp trong `exportJson` (đơn, mã, dòng hàng). Khung "lấy đơn → duyệt → viết" có 2 bản trong
  `exportCsv` và `exportJson` (Duplicated Code).
- **`findAllCouponCodes` trả `List<String[]>`.** `order_id` bị đổi sang chuỗi trong repository, rồi `ReportService` lại
  `Long.parseLong` ngược về số. Kiểu dữ liệu bị mất chỉ vì không có class nào cho cặp "đơn + mã" (Primitive Obsession).
- **3 truy vấn thay vì 1 + 2N** nhờ lấy toàn bộ rồi gom bằng `Map`. Đổi lại, toàn bộ dòng hàng và mã nằm trong bộ nhớ
  cùng lúc.

## Sau refactor

Làm lại ở plan P12. Số liệu tính sau bước dọn đường (tách `ExportService`, `CsvExporter` khỏi `ReportService`).

| Chỉ số                               | Bản thô                                                                                   | Sau refactor                                                                             |
|--------------------------------------|-------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| Số file                              | 4                                                                                         | 6: 2 code cũ (`Main`, `CsvExporter`) + 1 class mới + 2 test + file golden                |
| Số dòng                              | +219 -14 (code cũ +130 -13)                                                               | +196 -18 (code cũ +12 -4)                                                                |
| Số chỗ phải sửa                      | 8                                                                                         | 4 đoạn `git diff -U0` trong code cũ                                                      |
| Số câu truy vấn khi xuất JSON N đơn  | 3                                                                                         | 1 + 2N: `findAll` đọc mã và dòng hàng cho từng đơn. Có từ trước CR9, và tệ hơn bản thô   |
| Khung duyệt đơn nằm ở mấy hàm        | 2 (`exportCsv`, `exportJson`)                                                             | Không có khung riêng, mỗi định dạng một lời gọi `Collectors.joining`                     |
| Thêm định dạng XML tốn bao nhiêu chỗ | 3 (hàm `exportXml` chép khung duyệt, hàm escape XML, nhánh lệnh); khung duyệt thành 3 bản | 2: một class `OrderExporter` (gồm cả escape) và một mục trong `Main`                     |
| Bug / rủi ro                         | 0 bug; khung duyệt 2 bản; JSON viết tay                                                   | 0 bug; JSON vẫn viết tay; đọc toàn bộ đơn vào bộ nhớ                                     |

CSV escape thêm ký tự xuống dòng, vì từ CR12 tên khách có thể chứa nó.
