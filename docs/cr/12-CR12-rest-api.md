# CR12: REST API song song với dòng lệnh

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** P3 (Adapter), Facade, Replace Primitive with Object

## Yêu cầu

Đội mobile cần gọi hệ thống qua **HTTP + JSON**. Giao diện dòng lệnh vẫn giữ cho vận hành. Hai giao diện chạy **cùng
lúc** trên **cùng dữ liệu**. Chỉ dùng `com.sun.net.httpserver.HttpServer` của JDK, không thêm thư viện, kể cả thư viện
JSON.

### 1. Endpoint

| Method | Đường dẫn                               | Body gửi lên                              | Thành công                                                               |
|--------|-----------------------------------------|-------------------------------------------|--------------------------------------------------------------------------|
| `GET`  | `/products/{sku}`                       | —                                         | `200` `{"sku":"SKU1","name":"Ao-thun","price":150000,"stock":10}`        |
| `POST` | `/carts/{customer}/items`               | `{"sku":"SKU1","quantity":2}`             | `200` `{"customer":"alice","sku":"SKU1","quantity":2}`                   |
| `GET`  | `/carts/{customer}?coupons=SALE10,SHIP` | —                                         | `200` `{"subtotal":300000,"discount":30000,"shipping":0,"total":270000}` |
| `POST` | `/carts/{customer}/checkout`            | `{"coupons":["SALE10","SHIP"]}` hoặc `{}` | `201` `{"orderId":1,"total":270000}`                                     |
| `GET`  | `/orders/{id}`                          | —                                         | `200` `{"id":1,"customer":"alice","status":"PAID","total":270000}`       |

- Response luôn là JSON, `Content-Type: application/json; charset=utf-8`, key đúng thứ tự trong bảng, một dòng.
- `?coupons=` có thể trống hoặc không có.
- `{customer}` được URL-encode: `Nguyen%20Van%20A` là khách `Nguyen Van A`.

### 2. Lỗi

Body lỗi luôn là `{"error":"<MÃ LỖI>"}`, mã lỗi giống dòng lệnh.

| Status | Khi nào                                                          | Mã lỗi                                                                                                 |
|--------|------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------|
| `400`  | Body không đọc được, thiếu field, sai kiểu; id đơn không phải số | `BAD_REQUEST`                                                                                          |
| `402`  | Thanh toán thất bại                                              | `PAYMENT_FAILED`                                                                                       |
| `403`  | Khách bị khoá                                                    | `CUSTOMER_BLOCKED`                                                                                     |
| `404`  | Không tìm thấy                                                   | Mọi mã kết thúc bằng `_NOT_FOUND`; đường dẫn không tồn tại → `NOT_FOUND`                               |
| `405`  | Đúng đường dẫn, sai method                                       | `METHOD_NOT_ALLOWED`                                                                                   |
| `422`  | Các lỗi nghiệp vụ còn lại                                        | `OUT_OF_STOCK`, `CART_EMPTY`, các `COUPON_...` khác, `QUANTITY_LIMIT_EXCEEDED`, `FIRST_ORDER_LIMIT`... |
| `500`  | Lỗi hệ thống (database...)                                       | `INTERNAL_ERROR`                                                                                       |
| `503`  | Cửa hàng bảo trì                                                 | `SHOP_CLOSED`                                                                                          |

### 3. Chạy server

- `Main.startApi(int port)` trả về cổng thật. Truyền `0` thì hệ điều hành tự chọn cổng trống, test dùng cách này.
  `Main.stopApi()` tắt server.
- `main()` mở API ở cổng 8080 rồi vào vòng dòng lệnh như cũ.
- API và dòng lệnh dùng chung các object service.

### 4. Không đổi

Mọi lệnh dòng lệnh và output giữ nguyên. 131 test hiện có không sửa.

### Ví dụ

```
POST /carts/alice/items      {"sku":"SKU1","quantity":2}   →  200 {"customer":"alice","sku":"SKU1","quantity":2}
GET  /carts/alice                                          →  200 {"subtotal":300000,"discount":0,"shipping":30000,"total":330000}
POST /carts/alice/checkout   {}                            →  201 {"orderId":1,"total":330000}
GET  /orders/1                                             →  200 {"id":1,"customer":"alice","status":"PAID","total":330000}
GET  /orders/99                                            →  404 {"error":"ORDER_NOT_FOUND"}
POST /carts/alice/items      {"sku":"SKU1"}                →  400 {"error":"BAD_REQUEST"}
DELETE /products/SKU1                                      →  405 {"error":"METHOD_NOT_ALLOWED"}
```

### Test

File test mới `ApiE2ETest`, gọi API bằng `java.net.http.HttpClient`, có lúc kiểm tra chéo bằng lệnh dòng lệnh.

| Test                    | Kiểm tra                                                           |
|-------------------------|--------------------------------------------------------------------|
| `getProduct`            | `200` JSON sản phẩm                                                |
| `responseIsJson`        | Header `Content-Type: application/json; charset=utf-8`             |
| `getProductNotFound`    | `404 PRODUCT_NOT_FOUND`                                            |
| `addToCart`             | `200`, sau đó `cart show` ở dòng lệnh thấy hàng vừa thêm           |
| `addToCartOutOfStock`   | `422 OUT_OF_STOCK`                                                 |
| `addToCartBadBody`      | Thiếu `quantity` → `400 BAD_REQUEST`                               |
| `getCartWithCoupons`    | `?coupons=SALE10,SHIP` → giá đúng                                  |
| `getCartEmpty`          | `422 CART_EMPTY`                                                   |
| `checkout`              | `201`, `orderId` và `total` đúng                                   |
| `checkoutWithCoupons`   | Body có `coupons` → `201`, `total` đã giảm                         |
| `checkoutPaymentFailed` | `402 PAYMENT_FAILED`                                               |
| `checkoutBlocked`       | `403 CUSTOMER_BLOCKED`                                             |
| `checkoutMaintenance`   | `503 SHOP_CLOSED`                                                  |
| `getOrder`              | `200` JSON đơn hàng                                                |
| `getOrderNotFound`      | `404 ORDER_NOT_FOUND`                                              |
| `getOrderBadId`         | `/orders/abc` → `400 BAD_REQUEST`                                  |
| `unknownPath`           | `404 NOT_FOUND`                                                    |
| `wrongMethod`           | `405 METHOD_NOT_ALLOWED`                                           |
| `customerNameWithSpace` | Khách `Nguyen Van A` mua được, `GET /orders/1` trả đúng tên        |
| `cliSeesApiChanges`     | Thêm giỏ và checkout qua API → `order show 1` ở dòng lệnh thấy đơn |
| `apiSeesCliChanges`     | `cart add` ở dòng lệnh → `GET /carts/bob` thấy giỏ                 |

## Phân tích

### Gọi `ShopController` hay gọi thẳng service

| Cách                                                                                 | Lặp lại cái gì                                                                                                                     | Rủi ro                                                                                                                       |
|--------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------|
| API dịch request thành lệnh chữ, gọi `ShopController.handle`, rồi **đọc chữ trả về** | Phải biết định dạng output của từng lệnh để tách ngược lại (`OK order 1 total=330000`, 4 dòng `subtotal=...`)                      | Tên khách có dấu cách làm vỡ lệnh chữ (lệnh tách theo dấu cách). Đổi chữ ở dòng lệnh thì API hỏng mà không có lỗi biên dịch. |
| **API gọi thẳng service**                                                            | Phần "keo" của mỗi lệnh: đọc tham số, gom mã giảm giá, `try / catch` lỗi, đặt tên cho các vị trí trong `long[]`, định dạng kết quả | Hai giao diện có thể xử lý cùng một lỗi khác nhau                                                                            |

Chọn gọi thẳng service. Phần "keo" bị lặp, nhưng không phụ thuộc vào định dạng chữ của dòng lệnh.

### Mã lỗi sang HTTP status

Lỗi nghiệp vụ là `RuntimeException` mang một chuỗi. Hiện có khoảng 20 mã. Ánh xạ đặt ở **một hàm duy nhất** trong
`ApiServer`:

- Đuôi `_NOT_FOUND` → `404`. Mã `..._NOT_FOUND` mới sau này tự đúng.
- `PAYMENT_FAILED` → `402`, `CUSTOMER_BLOCKED` → `403`, `SHOP_CLOSED` → `503`.
- Còn lại → `422`.

Lỗi hệ thống (lỗi SQL) cũng là `RuntimeException`, chỉ khác là có `cause`. Phân biệt hai loại bằng
`e.getCause() != null`. Đây là quy ước ngầm: ai đó ném lỗi nghiệp vụ kèm `cause` thì API trả `500`.

### `long[]` của `showCart`

"Vị trí 0 là subtotal, 1 là discount, 2 là shipping, 3 là total" chỉ nằm trong comment của `CartService` và trong cách
`ShopController` dùng mảng. `ApiServer` là chỗ thứ ba phải biết điều này.

### JSON không có thư viện

- **Viết:** hàm escape `json()` của CR9 đang là `private` trong `ReportService`. Chuyển sang class `Json` dùng chung
  (`Json.quote`), và `ReportService` gọi lại nó, để luật escape chỉ có 1 bản.
- **Đọc:** viết tay bằng regex: `Json.readString(body, key)`, `readLong`, `readStringArray`. Chỉ đủ cho object phẳng như
  các body ở trên. Không đọc được object lồng nhau, và không kiểm tra JSON có hợp lệ hay không.

### Dùng chung object giữa hai luồng

`HttpServer` chạy handler trên luồng riêng, còn dòng lệnh chạy trên luồng `main`. Các trạng thái dùng chung đều không an
toàn khi hai luồng chạy cùng lúc:

| Trạng thái                         | CR       | Hậu quả nếu hai lệnh chạy cùng lúc      |
|------------------------------------|----------|-----------------------------------------|
| `HashMap` cache sản phẩm           | CR8      | `HashMap` có thể hỏng cấu trúc          |
| Chế độ thanh toán, `downRemaining` | CR5, CR8 | Lần trừ bộ đếm bị mất                   |
| Cờ bảo trì                         | CR11     | Luồng kia có thể không thấy giá trị mới |
| Kiểm tra kho rồi trừ kho           | Từ đầu   | Hai đơn cùng lấy món hàng cuối cùng     |

Cách đơn giản nhất mà đúng: **một khoá chung**. `Main.handle` và handler của API cùng `synchronized` trên một object,
nên mỗi lúc chỉ có một lệnh chạy. Đổi lại, không có lệnh nào chạy song song.

### Tên khách có dấu cách

Qua API, khách tên `Nguyen Van A` mua được. Ở dòng lệnh, `order show 1` vẫn in ra được, nhưng `cart show Nguyen Van A`
thì không gõ được. Hai giao diện giờ **không làm được những việc giống nhau**.

### Thêm giao diện thứ ba

Lặp lại toàn bộ phần "keo": đọc tham số, gom mã, đặt tên các vị trí `long[]`, ánh xạ lỗi, định dạng kết quả.

## Giải pháp đề xuất

### `util/Json` (class mới, chỉ có hàm `static`)

- `quote(String)`: escape `\` và `"`, bọc `"..."`. Đây là hàm chuyển từ `ReportService` sang.
- `isObject(body)`: body có dạng `{...}` không.
- `readString(body, key)`, `readLong(body, key)`, `readStringArray(body, key)`: đọc bằng regex. Không có key thì trả
  `null`.

### `ReportService`

Hàm `json()` private gọi `Json.quote`.

### `controller/ApiServer` (class mới)

- Một `HttpHandler` cho `/`. Tự tách đường dẫn thành các đoạn, giải mã URL từng đoạn, rồi chọn endpoint bằng chuỗi `if`
  theo method và đường dẫn, giống `ShopController`.
- Gọi thẳng `ProductService`, `CartService`, `OrderService`.
- `statusFor(code)`: một hàm ánh xạ mã lỗi sang status.
- Lỗi có `cause` (hoặc không có message) → `500 INTERNAL_ERROR`.
- Mọi xử lý nằm trong `synchronized (lock)`.

### `Main`

- Tạo `lock` chung. `handle` chạy trong `synchronized (lock)`.
- Tạo `ApiServer` với các service và `lock`.
- `startApi(port)` (chỉ nghe trên `127.0.0.1`), `stopApi()`. `main()` mở API ở cổng 8080.

## Chỗ phải sửa

| File                              | Việc                                                                        |
|-----------------------------------|-----------------------------------------------------------------------------|
| `util/Json.java` (mới)            | Viết và đọc JSON                                                            |
| `controller/ApiServer.java` (mới) | Định tuyến, gọi service, ánh xạ lỗi                                         |
| `service/ReportService.java`      | Import; `json()` gọi `Json.quote`                                           |
| `Main.java`                       | Import; khoá chung; tạo `ApiServer`; `startApi`, `stopApi`; `main()` mở API |
| `ApiE2ETest.java` (test, mới)     | 21 test API                                                                 |

`ShopController` và các service khác **không sửa**.

## Cái giá còn lại

- **Hai bộ "keo" cho hai giao diện.** `ShopController` và `ApiServer` cùng đọc tham số, gom mã giảm giá, `try / catch`
  lỗi, đặt tên cho các vị trí `long[]`. Đổi chữ ký một service là sửa cả hai.
- **Định tuyến viết tay**, là chuỗi `if` theo method và các đoạn đường dẫn. Thêm endpoint là thêm `if`.
- **Lỗi là chuỗi.** Ánh xạ status dựa vào tên mã (`_NOT_FOUND`) và vào việc có `cause` hay không. Mã lỗi mới cần status
  khác `422` thì phải nhớ sửa `statusFor`. Exception của thư viện có message (ví dụ `IllegalArgumentException` của SDK
  QuickPay) cũng sẽ bị coi là mã lỗi nghiệp vụ và trả `422`.
- **Đọc JSON bằng regex**: chỉ đúng với object phẳng, không kiểm tra JSON hợp lệ, chưa xử lý `\n`, `\t`, `\u...`, và
  mảng chứa chuỗi có dấu `]` sẽ đọc sai.
- **Khoá chung** làm mọi lệnh chạy tuần tự. Đúng, nhưng chậm khi nhiều người dùng cùng lúc.
- **Hai giao diện làm được những việc khác nhau**: dòng lệnh không gõ được tên có dấu cách.
- **Test API phải chép lại `setUp`** (xoá schema, thêm sản phẩm) của `MainE2ETest`.

## Hướng lâu dài

- **P3 (Adapter), theo kiểu Ports & Adapters (Hexagonal):** lõi nghiệp vụ có một bộ hàm rõ ràng (port). Dòng lệnh, API,
  bot chat là các adapter mỏng, chỉ dịch vào và ra.
- **Facade / application service:** `showCart` trả `CartSummary` (record có tên field) thay vì `long[]`. `checkout` trả
  kết quả có kiểu. Phần "keo" của các adapter còn rất mỏng.
- **Replace Primitive with Object:** lỗi là `ShopException` mang `ErrorCode` (enum). Mỗi mã biết loại của nó (không tìm
  thấy / vi phạm luật / hệ thống). Mỗi adapter ánh xạ theo loại, không theo tên chuỗi.

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
[ERROR] COMPILATION ERROR :
[ERROR] .../ApiE2ETest.java:[40,23] cannot find symbol
  symbol:   method startApi(int)
  location: variable app of type io.github.tuantha8203.Main
[ERROR] .../ApiE2ETest.java:[49,12] cannot find symbol
  symbol:   method stopApi()
  location: variable app of type io.github.tuantha8203.Main
[INFO] 2 errors
[INFO] BUILD FAILURE
```

Lần này "đỏ" là **lỗi biên dịch**, không phải test thất bại: `ApiE2ETest` gọi 2 hàm của `Main` chưa tồn tại.

### Sau khi sửa code

```
[INFO] Tests run: 152, Failures: 0, Errors: 0, Skipped: 0
```

131 test cũ cộng 21 test API. Không test cũ nào phải sửa.

Thử bằng tay khi chương trình đang chạy:

```
$ curl -i http://127.0.0.1:8080/products/SKU1
HTTP/1.1 404 Not Found
Content-type: application/json; charset=utf-8
Content-length: 29

{"error":"PRODUCT_NOT_FOUND"}
```

Database thật chưa có `SKU1`, nên `404` là đúng. API chạy song song với vòng dòng lệnh.

### Thống kê commit

Commit `878c592` (`cr12: REST API with JDK HttpServer alongside the command line`). Lệnh:
`git --no-pager show --stat=200 --numstat HEAD`

```
commit 878c59244b2e5de0444da69bd08b997b1b42ad08 (HEAD -> naive-cr)
Author: tuantha8203 <tuantha8203@gmail.com>
Date:   Thu Dec 17 22:22:38 2026 +0700

    cr12: REST API with JDK HttpServer alongside the command line

41      2       src/main/java/io/github/tuantha8203/Main.java
231     0       src/main/java/io/github/tuantha8203/controller/ApiServer.java
3       5       src/main/java/io/github/tuantha8203/service/ReportService.java
90      0       src/main/java/io/github/tuantha8203/util/Json.java
211     0       src/test/java/io/github/tuantha8203/ApiE2ETest.java
 src/main/java/io/github/tuantha8203/Main.java                  |  43 ++++++++++++++++++++++--
 src/main/java/io/github/tuantha8203/controller/ApiServer.java  | 231 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/service/ReportService.java |   8 ++---
 src/main/java/io/github/tuantha8203/util/Json.java             |  90 ++++++++++++++++++++++++++++++++++++++++++++++++++
 src/test/java/io/github/tuantha8203/ApiE2ETest.java            | 211 +++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 5 files changed, 576 insertions(+), 7 deletions(-)
```

### Số liệu

| Chỉ số                                           | Giá trị                                                                                                                                                                                                                                       |
|--------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file                                          | 5: 2 file code cũ sửa + 2 file code mới + 1 test mới                                                                                                                                                                                          |
| Số dòng                                          | +576 -7                                                                                                                                                                                                                                       |
| Code cũ phải sửa                                 | `Main` +41 -2, `ReportService` +3 -5 (tổng +44 -7)                                                                                                                                                                                            |
| File mới                                         | `ApiServer` +231, `Json` +90 (tổng +321)                                                                                                                                                                                                      |
| Test                                             | `ApiE2ETest` +211 (21 test). Không test cũ nào phải sửa.                                                                                                                                                                                      |
| Số chỗ phải sửa                                  | 11: `Main` 7 (import, field `apiServer` / `lock` / `httpServer`, tạo `ApiServer`, khoá trong `handle`, `startApi`, `stopApi`, `main()` mở / tắt API), `ReportService` 2 (import, `json()` gọi `Json.quote`), 2 file mới (`Json`, `ApiServer`) |
| Số chỗ sửa trong `ShopController` và các service | 0                                                                                                                                                                                                                                             |
| Số nơi biết ý nghĩa các vị trí của `long[]`      | 3: `CartService` (tạo ra), `ShopController`, `ApiServer`                                                                                                                                                                                      |
| Bug                                              | 0                                                                                                                                                                                                                                             |
| Rủi ro                                           | Phần "keo" có 2 bản; lỗi là chuỗi; đọc JSON bằng regex; khoá chung làm mọi lệnh tuần tự                                                                                                                                                       |

### Ghi chú

- **CR lớn nhất về số dòng trong 13 CR (+576), nhưng code cũ chỉ sửa +44 -7.** `ShopController` và mọi service **không
  đổi một dòng**. API được gắn thêm "bên cạnh", không chen vào giữa. Cái giá không nằm ở chỗ phải sửa, mà nằm ở **phần
  lặp lại**.
- **`ApiServer` (231 dòng) làm lại phần "keo" của `ShopController` cho 5 endpoint:** đọc tham số, gom mã giảm giá thành
  `String[]`, đặt tên cho `long[]` của `showCart`, `try / catch` rồi đổi lỗi thành output. `ApiServer` cũng là một chuỗi
  `if` dài theo đường dẫn, giống `ShopController` (Duplicated Code, Switch Statements, Large Class).
- **Kiểu dữ liệu nghèo của tầng service lộ ra khi có giao diện thứ hai.** `long[]` (vị trí nào là gì) và lỗi dạng chuỗi
  (`statusFor` phải đoán theo tên, theo `cause`) đều dùng được khi chỉ có dòng lệnh in ra chữ. Khi API cần tên field và
  HTTP status, mỗi adapter phải tự đoán lại ý nghĩa (Primitive Obsession).
- **Luật escape JSON giờ chỉ còn 1 bản** (`Json.quote`). `ReportService` gọi lại nó, nên CR9 và CR12 không lệch nhau.
- **Khoá chung che đi mọi vấn đề luồng** của cache (CR8), bộ đếm `down` (CR8), cờ bảo trì (CR11), và "kiểm tra kho rồi
  trừ kho", bằng cách không cho hai lệnh chạy cùng lúc. Đúng nhưng không mở rộng được.
- **Hai giao diện không còn ngang nhau:** API tạo được khách tên có dấu cách, dòng lệnh không gõ được tên đó.
- **Lần đầu "đỏ" là lỗi biên dịch** thay vì test thất bại, vì test gọi một hàm của `Main` chưa tồn tại (`startApi`).

## Sau refactor

Làm lại ở plan P6. Số liệu tính sau bước dọn đường (tách `ShopInput` khỏi `ShopController`).

| Chỉ số                                      | Bản thô                                                                                            | Sau refactor                                                                                              |
|---------------------------------------------|----------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------|
| Số file                                     | 5                                                                                                  | 5: 1 code cũ (`Main`) + 2 class mới + 2 test                                                              |
| Số dòng                                     | +576 -7 (code cũ +44 -7)                                                                           | +740 -1 (code cũ +50 -1); thêm nhiều nhất ở phần đọc JSON và test                                         |
| Số chỗ phải sửa                             | 11                                                                                                 | 10 đoạn `git diff -U0`, tất cả trong `Main`                                                               |
| Số nơi biết ý nghĩa các vị trí của `long[]` | 3                                                                                                  | 0, `PriceBreakdown` có tên field                                                                          |
| Ánh xạ lỗi nằm ở đâu, dựa vào gì            | 2 nơi: `ShopController` in `ERROR <mã>`; `ApiServer.statusFor` đoán theo tên chuỗi và theo `cause` | Vẫn 2 nơi, vì mỗi giao diện báo lỗi một kiểu; cả hai dựa vào `ErrorCode`, quên mã mới thì không biên dịch |
| Thêm giao diện thứ ba phải lặp những gì     | Đọc tham số, gom mã, đặt tên `long[]`, ánh xạ lỗi, định dạng output, khoá chung                    | Đọc tham số, ánh xạ lỗi, định dạng output, khóa chung                                                     |
| Bug / rủi ro                                | 0 bug; "keo" 2 bản; lỗi là chuỗi; khoá chung                                                       | 0 bug; khóa chung vẫn làm mọi lệnh tuần tự                                                                |

Khác với bản thô:

- Body đọc xong mới lấy khóa, và mỗi request một luồng ảo. Ở bản thô, một client gửi body chậm làm đứng cả dòng lệnh.
- JSON sai cú pháp hoặc sai kiểu thì `400`. Bản thô đọc bằng regex nên `{"coupons":[1]}` được coi là không có mã nào và vẫn đặt đơn.
- Cổng 8080 bận thì dòng lệnh vẫn chạy, chỉ in ra là không mở được API.
