# code-design-lab

Dự án tự học thiết kế code: OOP, FP, SOLID và design pattern, trên một cửa hàng online nhỏ chạy bằng dòng lệnh.

Cách học: viết một bản "thô" chạy đúng nhưng không có thiết kế gì, thử thêm 13 yêu cầu mới vào đó để xem đau ở đâu, rồi
refactor từng bước và làm lại đúng 13 yêu cầu ấy để so sánh.

**Java 25 · Maven · JUnit 5 · JDBC · PostgreSQL 18 · Flyway.** Không dùng Spring, mọi thứ được nối bằng tay trong `Main`.

## Kết quả

Số dòng phải đổi **trong code cũ** khi làm cùng một yêu cầu:

| Yêu cầu | Bản thô | Sau refactor |
| --- | --- | --- |
| Thêm loại mã giảm giá | +28 | +2 |
| Ghi log, thử lại, cache | +220 -52 | +47 -6 |
| Xuất dữ liệu ra JSON | +130 -13 | +12 -4 |
| Áp hai mã cùng lúc | +145 -56 | +121 -51 |

Thêm **một loại của thứ đã có** thì rẻ đi nhiều. Đổi **một giả định nằm ở mọi tầng**, như dòng cuối, thì gần như không rẻ đi.

Cái giá: code chính từ 31 lên 125 file, và phần lớn yêu cầu chạm nhiều file hơn trước. Số liệu đầy đủ ở
[nhật ký đau](docs/nhat-ky-dau.md).

## Chạy thử

Cần JDK 25, Maven và Docker. Chạy mọi lệnh từ thư mục gốc.

```bash
cp .env.example .env
docker compose up -d --wait
mvn -q compile
java -cp "target/classes:$(mvn -q dependency:build-classpath -Dmdep.outputFile=/dev/stdout)" io.github.tuantha8203.Main
```

Một phiên làm việc (lược bỏ dòng thông báo email và SMS):

```
> payment set ok
OK payment ok
> product add SKU1 Ao-thun 150000 10
OK product SKU1
> coupon add SALE10 PERCENT 10 50000 2099-12-31 0 100
OK coupon SALE10
> cart add alice SKU1 2
OK cart alice SKU1 2
> cart show alice SALE10
subtotal=300000
discount=30000
shipping=30000
total=300000
> checkout alice SALE10
OK order 1 total=300000
> order ship 1
OK order 1 SHIPPING
> order cancel 1
ERROR INVALID_STATUS
```

Thanh toán mặc định thành công hay thất bại ngẫu nhiên, nên gõ `payment set ok` trước. Gõ `exit` để thoát. Danh sách lệnh
đầy đủ nằm ở đầu file [MainE2ETest.java](src/test/java/io/github/tuantha8203/MainE2ETest.java).

Khi chương trình đang chạy, REST API mở ở `http://127.0.0.1:8080`:

```bash
curl http://127.0.0.1:8080/carts/alice
```

Các đường dẫn khác ở [tài liệu REST API](docs/cr/12-CR12-rest-api.md).

## Chạy test

PostgreSQL phải đang chạy.

```bash
mvn clean test
```

## Cấu trúc code

```
controller/   đọc lệnh hoặc request HTTP, in kết quả
service/      nghiệp vụ: giá, đặt hàng, thanh toán, báo cáo
repository/   chỉ có interface
model/        dữ liệu và luật của từng thứ: Money, Order, Coupon...
infra/        phần nối ra ngoài: JDBC, email, cổng thanh toán, cache
external/     giả làm SDK của bên thứ ba
Main          nơi duy nhất nối mọi thứ lại với nhau
```

`service`, `repository`, `model` và `controller` không được import `infra` hay `java.sql`.

## Đọc gì trước

| Bạn muốn | Đọc |
| --- | --- |
| Học từng nguyên tắc, từng pattern | [docs/learning](docs/learning), 27 bài, bắt đầu từ [bài 01](docs/learning/01-NT1-luoi-an-toan.md) |
| Tra thuật ngữ code smell | [docs/code-smell.md](docs/code-smell.md) |
| Xem vì sao chọn OOP hay FP ở từng chỗ | [docs/adr](docs/adr), 7 quyết định |
| Xem từng yêu cầu thay đổi đã làm ra sao | [docs/cr](docs/cr) |
| Xem bản thô đau ở đâu | [NOTES.md](NOTES.md) |
| Xem toàn bộ kế hoạch | [docs/spec.md](docs/spec.md) |

## So sánh các phiên bản

| Nhánh, tag | Là gì |
| --- | --- |
| `v1-naive` | Bản thô ban đầu, 8 tính năng |
| `naive-cr` (tag `v1-naive-cr`) | Bản thô sau khi thêm 13 yêu cầu |
| `main` | Bản đã refactor, thêm yêu cầu thứ 14 (flash sale) |

Ví dụ, xem luồng đặt hàng trước khi refactor:

```bash
git show v1-naive-cr:src/main/java/io/github/tuantha8203/service/OrderService.java
```

Đổi qua lại giữa `naive-cr` và `main` thì dùng database riêng cho mỗi nhánh, vì hai bên có migration trùng số, và chạy
`mvn clean` sau khi đổi.

## Giới hạn đã biết

Đây là dự án để học, chưa dùng được cho cửa hàng thật:

- `checkout` và `cancelOrder` không có transaction, nên lỗi giữa chừng có thể đã thu tiền mà chưa lưu đơn.
- Mỗi lúc chỉ một lệnh được chạy, và cách chặn đó chỉ đúng khi chạy một tiến trình.
- Cổng thanh toán, email và SMS đều là giả lập. REST API không có đăng nhập và chỉ nghe trên máy này.
