# NOTES — bản thô (v1-naive)

Bản thô: 8 tính năng, 31/31 test E2E xanh. Code chia layer controller / service /
repository / model như bình thường, không interface, không pattern.

File này ghi lại những chỗ "đau" nhận ra khi viết bản thô. Đây là đầu vào cho giai
đoạn 2: mỗi plan refactor phải chỉ ra được nó giải quyết mục nào ở đây.

---

## 1. Model và dữ liệu

- **Setter cho mọi field** (`Product`, `Coupon`, `Order`...). Code nào cũng sửa được
  giá, tồn kho, trạng thái, kể cả gán số âm. Không có gì bảo vệ dữ liệu hợp lệ.
- **`findBySku`, `findByCode`, `findById` trả về `null`** khi không tìm thấy. Người gọi
  phải tự nhớ kiểm tra `null`.
- **Tiền là `long` trần.** Không có gì nói đây là VND, không có gì chặn số âm.
- **Chuỗi viết tay mang ý nghĩa nghiệp vụ:** loại mã `"PERCENT"` / `"FIXED"`, trạng thái
  `"PAID"` / `"SHIPPING"` / `"COMPLETED"`. Gõ sai một chữ là không có compiler nào báo.
- **`Coupon` gom chung field của mọi loại mã.** `maxDiscount` vô nghĩa với FIXED. Ý nghĩa
  của `value` đổi theo `type` (phần trăm hay số tiền), chỉ người nhớ luật mới biết.
- **`maxDiscount = 0` nghĩa là "không giới hạn"**, một giá trị đặc biệt ngầm định.
- **Không kiểm tra dữ liệu đầu vào:** PERCENT 150%, giá trị âm, loại mã lạ đều lưu được.
- **`long[]` và `List<String[]>` thay cho kiểu dữ liệu thật** (`showCart`, báo cáo).
  `result[2]` là gì? Phải đọc comment mới biết.
- **`new Order(0, ...)` rồi mới `setId`.** Id `0` nghĩa là "chưa lưu", và id đổi được.

## 2. Logic bị lặp

- **Tính subtotal, kiểm tra mã và tính discount bị chép ra hai nơi**
  (`CartService.showCart` và `OrderService.checkout`). Hai bản đã lệch nhau ngay từ đầu:
  `cart show` không kiểm tra `ALREADY_USED` / `USAGE_LIMIT`. Khách xem giỏ thấy được
  giảm, bấm checkout lại bị báo lỗi.
- **`findAll` chép nguyên đoạn đọc `Order` từ `ResultSet` của `findById`.**
- **`shipOrder` và `completeOrder` gần như giống hệt nhau**, các nhánh controller tương
  ứng cũng vậy.
- **Khối `try/catch` lặp lại ở nhiều nhánh controller.**
- **Ba vòng lặp `StringBuilder` gần giống nhau** trong `ReportService`, chỉ để nối dòng.
- **Số `30000` (phí ship) và `100` viết cứng** ở nhiều chỗ.

## 3. Class và method làm quá nhiều việc

- **`ShopController.handle`** là chuỗi khoảng 20 khối `if`. Thêm lệnh mới là phải sửa
  method này. Thứ tự các khối có ý nghĩa (điều kiện `parts.length == 3` từng chặn mất
  `cart show` có mã).
- **`CartService`** vừa quản lý giỏ, vừa tính tiền, vừa kiểm tra luật mã, vừa tính từng
  loại discount.
- **`OrderService.checkout`** khoảng 70 dòng: đọc giỏ, tính tiền, kiểm tra mã, gọi thanh
  toán, ghi database, gửi email. Constructor nhận 6 thứ.
- **`OrderRepository`** vừa CRUD đơn hàng, vừa đếm lượt dùng mã, vừa chạy 4 truy vấn báo
  cáo.
- **Định dạng đầu ra nằm lung tung:** `product show` / `cart show` / `order show` ghép
  chuỗi trong controller, báo cáo lại ghép chuỗi trong service.

## 4. Phụ thuộc cứng vào class cụ thể

- **`PaymentService` dùng chuỗi `mode` và `Math.random()`.** Không thay được bằng cổng
  thanh toán thật mà không sửa `OrderService`.
- **`EmailService` chỉ là `System.out.println`, gọi thẳng trong `checkout`.** Muốn thêm
  SMS, ghi log, cộng điểm là phải sửa `checkout`. Email lỗi thì checkout lỗi theo.
- **`LocalDate.now()` gọi thẳng trong service.** Test không điều khiển được thời gian.
  `couponExpiringTodayIsValid` có thể đỏ nếu chạy đúng lúc nửa đêm.
- **Service tự nhận repository cụ thể qua constructor.** Đổi signature là phải sửa cả
  `Main` (đã gặp: thêm `CouponRepository` vào `CartService` phải sửa 3 nơi, sót 1 nơi
  vẫn compile được, chỉ lộ ra khi chạy test).

## 5. Khó mở rộng

- **Thêm loại mã mới** (mua 2 tặng 1, miễn phí ship) → mở `if / else if` ra sửa, ở cả hai
  nơi tính discount.
- **Thêm trạng thái đơn mới** (`CANCELLED`, `REFUNDED`) → luật chuyển trạng thái rải rác
  khắp `OrderService`. Hiện không có luật nào cả: complete khi còn `PAID` được, ship lại
  đơn đã `COMPLETED` cũng được.
- **Thêm định dạng xuất mới** (JSON, Excel) → thêm method vào `ReportService`, thêm nhánh
  vào controller.
- **Thêm lệnh mới** → thêm khối `if` vào `handle`.

## 6. Xử lý lỗi

- **Lỗi nghiệp vụ báo bằng `RuntimeException`, mã lỗi là chuỗi trong message.** Người gọi
  không biết method nào có thể ném lỗi gì.
- **Controller `catch (RuntimeException e)` quá rộng.** Lỗi kết nối database cũng bị in
  ra thành `ERROR org.postgresql...`, trông như lỗi nghiệp vụ.
- **Mọi `SQLException` bị bọc thành `RuntimeException`.** Lỗi kết nối và lỗi trùng khoá
  trông giống hệt nhau.
- **Lệnh đúng tên nhưng sai tham số làm chương trình chết:** thiếu tham số →
  `ArrayIndexOutOfBoundsException`; `order show abc`, `report top-products abc` →
  `NumberFormatException`; ngày sai định dạng → `DateTimeParseException`.
- **Ở chế độ tương tác, một exception lọt ra là thoát cả vòng lặp.**
- **`cart remove` sản phẩm không có trong giỏ vẫn trả về `OK`.**
- **Phân tích lệnh bằng `split(" ")`.** Tên có dấu cách không nhập được.

## 7. Database và chạy đồng thời

- **Checkout không có transaction.** Lưu đơn, lưu dòng hàng, trừ kho, xoá giỏ là các lần
  gọi riêng, mỗi lần một connection. Lỗi giữa chừng → dữ liệu nửa vời. Tệ nhất: tiền đã
  trừ mà lưu đơn thất bại.
- **Race condition:** kiểm tra rồi mới ghi, hai bước tách rời. Áp dụng cho tồn kho (kho
  có thể âm), lượt dùng mã (mã "dùng 1 lần" bị dùng 2 lần), trạng thái đơn. *(Thuộc chủ đề transaction / lock — để dành
  cho `db-lab`.)*
- **N+1 query:** `findBySku` gọi cho từng dòng giỏ, ở checkout còn gọi hai lần mỗi dòng.
- **`findAll` đọc toàn bộ đơn vào bộ nhớ** để xuất CSV.
- **Lượt dùng mã suy ra từ việc đếm đơn có `coupon_code`.** Doanh thu tính mọi đơn bất kể
  trạng thái. Sau này có huỷ đơn thì cả hai đều sai mà không ai biết.
- **CSV tự ghép tay**, không xử lý dấu phẩy, dấu ngoặc kép trong dữ liệu.

## 8. Kiểm thử

- **Chỉ test được qua E2E, phải dựng cả PostgreSQL.** Không có cách test riêng phần tính
  discount hay luật mã giảm giá.
- **Log test lẫn dòng `[EMAIL] ...`.** Test không tắt được, cũng không kiểm tra được việc
  gửi email.
- **Test phụ thuộc đồng hồ thật** (mã hết hạn hôm nay).

## 9. Giới hạn nghiệp vụ đã chấp nhận (không phải lỗi, ghi lại để nhớ)

- Checkout lấy **nguyên giỏ hàng**, không chọn từng món.
- Giỏ hàng **không giữ chỗ trong kho**; tồn kho được kiểm tra lại lúc checkout.
- Mỗi đơn dùng tối đa **một mã**; mỗi khách dùng **một mã cụ thể đúng một lần**; tổng
  lượt của mã không vượt `maxUses`.
- Đơn có **3 trạng thái**: `PAID → SHIPPING → COMPLETED`. Không có `PENDING` vì thanh
  toán được gọi trước khi tạo đơn.

---

## Hướng xử lý ở giai đoạn 2 (đối chiếu với `docs/plans/`)

| Vấn đề                                                   | Hướng xử lý                                                         |
|----------------------------------------------------------|---------------------------------------------------------------------|
| Setter khắp nơi, dữ liệu không được bảo vệ               | Đóng gói (encapsulation), object bất biến, record                   |
| `null`, `long[]`, `String[]`, tiền là `long`             | Value object (`Money`), record, `Optional`                          |
| Chuỗi `"PERCENT"`, `"PAID"`...                           | Enum, sealed interface                                              |
| Class / method làm quá nhiều việc                        | SRP                                                                 |
| `if / else if` theo loại mã                              | OCP + Strategy (OOP) / sealed interface + pattern matching (FP)     |
| Logic tính tiền bị chép hai nơi                          | Tách thành một hàm thuần (pure function) dùng chung                 |
| Luật chuyển trạng thái đơn                               | State pattern (OOP) / sealed interface + hàm chuyển trạng thái (FP) |
| `PaymentService`, `EmailService`, `LocalDate.now()` cứng | DIP: interface + inject (`PaymentGateway`, `Clock`)                 |
| Email gọi thẳng trong checkout                           | Observer / domain event                                             |
| `OrderRepository` phình to                               | ISP: tách interface theo người dùng                                 |
| Lỗi nghiệp vụ là `RuntimeException` + chuỗi              | Exception có kiểu riêng, hoặc `Result` / `Either` (FP)              |
| Chuỗi `if` trong controller                              | Command pattern                                                     |
| Định dạng xuất CSV / JSON                                | Strategy, hoặc Template Method                                      |
| Vòng lặp `StringBuilder` trong báo cáo                   | Stream, `Collectors.joining`, `groupingBy`                          |
| Không test riêng được logic                              | Hệ quả tự nhiên khi đã làm DIP + hàm thuần                          |