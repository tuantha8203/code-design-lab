# code-design-lab: spec

Cập nhật 2026-12-12. `code-design-lab` là một lab học thiết kế code: OOP, FP, SOLID và design pattern, qua một dự án
refactor. File này mô tả dự án, bản đồ áp dụng và giai đoạn 1. Mỗi plan của giai đoạn 2 nằm trong một file riêng ở thư
mục [`plans/`](plans/), đi kèm một file learning cùng tên ở thư mục [`learning/`](learning/) để ghi lại bạn học được gì
từ plan đó.

Cấu trúc thư mục:

```
code-design-lab/
├── docs/
│   ├── spec.md          # file này
│   ├── code-smell.md    # giải thích các thuật ngữ code smell
│   ├── plans/           # 27 plan của giai đoạn 2
│   ├── learning/        # 27 file learning, mỗi plan một file, cùng tên với file plan
│   └── adr/             # ADR cho các lựa chọn OOP/FP (plan F1–F7)
├── src/main/java/io/github/tuantha8203/
│   ├── Main.java        # điểm vào: vòng lặp CLI và handle(command) cho test
│   ├── config/          # AppConfig: đọc .env, dựng JDBC URL
│   ├── controller/      # ShopController: phân tích lệnh, ghép chuỗi kết quả
│   ├── service/         # Product, Cart, Coupon, Order, Report, Payment, Email
│   ├── repository/      # Database (Flyway, connection), Product, Cart, Coupon, Order
│   └── model/           # Product, CartItem, Coupon, Order, OrderLine
├── src/main/resources/db/migration/   # V1–V5: products, cart_items, coupons, orders, order_lines
├── src/test/java/io/github/tuantha8203/MainE2ETest.java   # 31 test e2e
├── docker-compose.yaml  # PostgreSQL 18
├── .env.example         # cấu hình kết nối; .env thật không commit
└── NOTES.md             # chỗ thấy ngại sửa, viết sau giai đoạn 1
```

## Cách học

Một dự án duy nhất, đi qua hai giai đoạn. Giai đoạn 1: làm thô cho chạy được, rồi dùng các yêu cầu thay đổi để làm lộ ra
chỗ đau. Giai đoạn 2: nhìn nhận vấn đề và chọn giải pháp, chia thành 27 plan nhỏ; mỗi plan là một phần kiến thức (SOLID
có 5 plan, mỗi design pattern một plan) và áp vào một chỗ cụ thể trong code.

Nguyên tắc xuyên suốt:

- **Chưa thấy đau thì chưa refactor.** Mỗi pattern hay nguyên tắc SOLID đưa vào phải trả lời được câu hỏi: nó chữa nỗi
  đau nào trong nhật ký? Không trả lời được thì đó là over-engineering.
- **Đo trước và sau.** Với mỗi yêu cầu thay đổi, ghi số file phải sửa, thời gian, số bug sinh ra. Refactor xong, làm lại
  đúng yêu cầu đó và đo lại.
- **Bước nhỏ, luôn xanh.** Mỗi bước refactor nhỏ, chạy test, xanh thì commit, đỏ thì quay về (mục 9.1.2 của tài liệu).
- **Chỗ phải chọn giữa OOP và FP thì làm cả hai.** Mỗi phương án một nhánh git, cùng giải một yêu cầu, so sánh, rồi chọn
  và ghi lý do vào một ADR ngắn (Architecture Decision Record: bối cảnh, các phương án, quyết định, cái giá).
- **Dùng tài liệu "Viết & thiết kế phần mềm tốt" làm sách tham chiếu.** Dự án dùng cùng domain cửa hàng và mã giảm giá
  với tài liệu, nên mỗi plan trỏ thẳng tới mục tương ứng.

## Đề bài

`code-design-lab` là backend của một cửa hàng online nhỏ, chạy bằng CLI. Domain đủ nhỏ để làm một mình, nhưng có đủ chỗ
cho Strategy, Adapter, State, Observer, Decorator và nhiều chỗ phải chọn giữa OOP và FP.

**Công nghệ:** Java 25 (record, sealed interface, pattern matching trong `switch`), Maven, JUnit 5. Lưu trữ dùng
PostgreSQL chạy bằng Docker Compose, cấu hình trong `.env`, schema quản lý bằng Flyway. Không dùng Spring. Chạy bằng
CLI; REST chỉ xuất hiện ở CR12. Không làm UI, không làm đăng nhập.

| # | Tính năng         | Quy tắc nghiệp vụ                                                                                                                                                                                                                                            |
|---|-------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 1 | Danh mục sản phẩm | Thêm, xem sản phẩm; mỗi sản phẩm có giá và tồn kho                                                                                                                                                                                                           |
| 2 | Giỏ hàng          | Thêm, bớt sản phẩm; thêm cùng sản phẩm thì cộng dồn; không vượt tồn kho; xem trước giá sau giảm                                                                                                                                                              |
| 3 | Mã giảm giá       | Hai loại: giảm theo phần trăm (có mức trần, trần 0 là không giới hạn) và giảm số tiền cố định (không quá tạm tính). Mỗi mã có hạn dùng (dùng được trong ngày hết hạn), giá trị đơn tối thiểu, mỗi khách dùng một mã cụ thể một lần, tổng số lượt có giới hạn |
| 4 | Checkout          | Lấy nguyên giỏ hàng; tính tạm tính, tiền giảm, phí ship cố định 30.000đ, tổng; kiểm tra lại tồn kho; trừ tồn kho; tạo đơn; xóa giỏ                                                                                                                           |
| 5 | Thanh toán        | `PaymentService` giả lập, 3 chế độ `ok` / `fail` / `random` (50/50), đổi bằng lệnh `payment set`. Thanh toán thất bại thì không thay đổi gì                                                                                                                  |
| 6 | Thông báo         | Gửi email xác nhận khi đặt hàng thành công (`EmailService` in ra console)                                                                                                                                                                                    |
| 7 | Trạng thái đơn    | Đã thanh toán (`PAID`) → Đang giao (`SHIPPING`) → Hoàn tất (`COMPLETED`). Không có trạng thái "Mới" vì thanh toán được gọi trước khi tạo đơn                                                                                                                 |
| 8 | Báo cáo admin     | Doanh thu theo ngày, top sản phẩm, tổng tiền giảm theo từng mã; xuất CSV                                                                                                                                                                                     |

Tiền tính bằng VND, là số nguyên. Hợp đồng đầy đủ của các lệnh CLI, chuỗi kết quả và mã lỗi nằm trong comment đầu file
`MainE2ETest.java`.

## Bản đồ áp dụng

`code-design-lab` có 5 chỗ chính cho SOLID, 13 chỗ cho design pattern và 7 chỗ phải chọn giữa OOP và FP. Mỗi chỗ gắn với
một yêu cầu thay đổi (CR) ở giai đoạn 1 và một plan ở giai đoạn 2. Bảng này cho biết trước nỗi đau sẽ xuất hiện ở đâu.

### Chỗ dùng SOLID

| Nguyên tắc                    | Chỗ chính trong code-design-lab                 | Ở bản thô trông thế nào                                                                                                                                               | CR  | Chỗ khác cũng áp dụng được                                                     | Plan                                       |
|-------------------------------|-------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|-----|--------------------------------------------------------------------------------|--------------------------------------------|
| **S** — Single Responsibility | `CartService`, `OrderService`, `ShopController` | `CartService` vừa quản lý giỏ, vừa tính tiền, vừa kiểm tra luật mã. `OrderService.checkout` khoảng 70 dòng, 6 dependency. `ShopController.handle` khoảng 20 khối `if` | CR2 | Tách phần lấy số liệu báo cáo khỏi phần định dạng output trong `ReportService` | [S1](plans/03-S1-single-responsibility.md) |
| **O** — Open/Closed           | Cách tính các loại mã giảm giá                  | `if`/`else if` theo `coupon.getType()` lặp ở 2 nơi: `CartService.showCart` và `OrderService.checkout`                                                                 | CR1 | Phí ship (CR10), kênh thông báo (CR6), định dạng xuất (CR9)                    | [S2](plans/09-S2-open-closed.md)           |
| **L** — Liskov Substitution   | Hai cổng thanh toán sau một interface chung     | Chưa có ở bản thô; xuất hiện khi làm CR5: cổng cũ trả `boolean`, `QuickPay` trả mã lỗi và xác nhận qua callback                                                       | CR5 | Repository JDBC và bản in-memory phải cư xử giống nhau                         | [S3](plans/17-S3-liskov-substitution.md)   |
| **I** — Interface Segregation | `OrderRepository`                               | Một class gồm CRUD đơn hàng, đếm lượt dùng mã và 4 truy vấn báo cáo; checkout chỉ cần vài method nhưng phụ thuộc cả class                                             | CR4 | `PaymentGateway` có `refund()` trong khi một cổng không hỗ trợ hoàn tiền (CR7) | [S4](plans/05-S4-interface-segregation.md) |
| **D** — Dependency Inversion  | Phần tính giá và checkout                       | `CartService`, `OrderService` gọi thẳng repository JDBC cụ thể, `PaymentService`, `EmailService` và `LocalDate.now()`                                                 | CR4 | Gửi email/SMS qua `Notifier`; đọc giờ qua `Clock` để test hạn dùng mã          | [S5](plans/04-S5-dependency-inversion.md)  |

### Chỗ dùng design pattern

| Pattern                 | Nhóm     | Chỗ trong code-design-lab                                                | Vấn đề nó giải quyết                                                    | CR   | Plan                                         |
|-------------------------|----------|--------------------------------------------------------------------------|-------------------------------------------------------------------------|------|----------------------------------------------|
| Factory                 | Khởi tạo | Tạo đúng loại `Discount` từ dòng dữ liệu có cột `type`                   | Lệnh `new` đúng class rải rác khắp nơi                                  | CR1  | [P1](plans/10-P1-factory.md)                 |
| Builder                 | Khởi tạo | Dựng `Order` và dữ liệu test                                             | Constructor nhiều tham số; mỗi test tốn nhiều dòng chuẩn bị             | CR4  | [P2](plans/06-P2-builder.md)                 |
| Adapter                 | Cấu trúc | Bọc `QuickPay` cho khớp interface `PaymentGateway`                       | API bên thứ ba khác hẳn API mình cần                                    | CR5  | [P3](plans/16-P3-adapter.md)                 |
| Composite               | Cấu trúc | `CombinedDiscount` chứa nhiều `Discount`, áp theo thứ tự                 | Người gọi phải phân biệt một mã hay nhiều mã                            | CR3  | [P4](plans/12-P4-composite.md)               |
| Decorator               | Cấu trúc | Log, retry quanh `PaymentGateway`; cache quanh danh mục sản phẩm         | Code phụ chen vào giữa logic nghiệp vụ                                  | CR8  | [P5](plans/18-P5-decorator.md)               |
| Facade                  | Cấu trúc | `CheckoutService.checkout(...)` dùng chung cho CLI và REST               | Luồng checkout bị chép ở hai nơi                                        | CR12 | [P6](plans/23-P6-facade.md)                  |
| Strategy                | Hành vi  | Phí vận chuyển theo phương thức giao, khách chọn lúc chạy                | `if`/`else` theo phương thức giao trong checkout                        | CR10 | [P7](plans/15-P7-strategy.md)                |
| Specification           | Hành vi  | Điều kiện áp mã: hạn dùng, đơn tối thiểu, mỗi khách một lần, còn lượt    | Điều kiện rải rác, không ghép hay tái dùng được                         | CR3  | [P8](plans/13-P8-specification.md)           |
| Chain of Responsibility | Hành vi  | Các bước kiểm tra trước checkout                                         | Chuỗi `if` dài, thứ tự gắn cứng                                         | CR11 | [P9](plans/14-P9-chain-of-responsibility.md) |
| State                   | Hành vi  | Vòng đời đơn hàng                                                        | Không có luật chuyển trạng thái; có thể ra trạng thái vô lý             | CR7  | [P10](plans/20-P10-state.md)                 |
| Observer                | Hành vi  | Việc phụ sau khi đặt hàng: email, SMS, điểm thưởng                       | Checkout phải biết và gọi thẳng từng việc                               | CR6  | [P11](plans/22-P11-observer.md)              |
| Template Method         | Hành vi  | Xuất báo cáo CSV và JSON                                                 | Copy cả hàm xuất chỉ để đổi định dạng                                   | CR9  | [P12](plans/24-P12-template-method.md)       |
| Command (tùy chọn)      | Hành vi  | Thao tác admin có hoàn tác; các nhánh lệnh trong `ShopController.handle` | Không lưu được "vừa làm gì" để đảo ngược; thêm lệnh phải sửa chuỗi `if` | CR13 | [P13](plans/26-P13-command-tuy-chon.md)      |

Repository và Value Object cũng được dùng, nhưng nằm trong plan S5 và F1.

### Chỗ phải chọn giữa OOP và FP

| Chỗ trong code-design-lab          | Phương án OOP                                     | Phương án FP                                              | Câu hỏi giúp chọn                                                  | Plan                                                            |
|------------------------------------|---------------------------------------------------|-----------------------------------------------------------|--------------------------------------------------------------------|-----------------------------------------------------------------|
| `Money`, `Order`                   | Object đóng gói, chỉ đổi qua method giữ invariant | `record` bất biến; mỗi thay đổi trả object mới            | Có nơi nào khác đang giữ reference tới object này không?           | [F1](plans/02-F1-bat-bien-va-value-object.md)                   |
| Các loại mã giảm giá               | Interface + một class cho mỗi loại                | `sealed interface` + `record` + `switch` pattern matching | Sau này hay thêm loại mới, hay thêm thao tác mới?                  | [F2](plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)        |
| Tính giá đơn hàng                  | Service có field, đọc database bên trong          | Hàm thuần: nhận dữ liệu, trả kết quả, không I/O           | Có cần test nhanh mà không dựng hạ tầng không?                     | [F3](plans/07-F3-ham-thuan-functional-core-imperative-shell.md) |
| Mã hết hạn, hết hàng, database lỗi | Exception                                         | `Result`/`Either` trả về như giá trị                      | Người gọi có buộc phải xử lý lỗi này không?                        | [F4](plans/08-F4-exception-hay-result.md)                       |
| Phí ship; log và retry             | Class Strategy, class Decorator                   | Lambda, higher-order function                             | Biến thể có cấu hình hay trạng thái riêng, có cần tên riêng không? | [F5](plans/19-F5-ham-hay-object.md)                             |
| Số liệu báo cáo                    | Vòng lặp với biến cộng dồn                        | `map`, `filter`, `groupBy`, `reduce`                      | Phép biến đổi có đọc được như một câu không?                       | [F6](plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)    |
| Vòng đời đơn hàng                  | State pattern                                     | Mỗi trạng thái một kiểu riêng mang dữ liệu riêng          | Mỗi trạng thái có dữ liệu riêng không?                             | [F7](plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)           |

## Giai đoạn 1 — bước 1: làm bản thô ✅

Đã xong: 8 tính năng, 31 test e2e xanh, tag `v1-naive`, `NOTES.md`.

Cách đã viết (như khi bị deadline đuổi):

- Chia layer controller / service / repository / model như bình thường. Không interface, không pattern.
- Tính giá ở đâu cần thì viết ở đó: xem trước giỏ (`CartService.showCart`) và checkout (`OrderService.checkout`), chép
  cho nhanh.
- Phân loại mã và trạng thái đơn bằng `String` cùng `if`.
- Service gọi thẳng repository JDBC cụ thể, `PaymentService`, `EmailService` và `LocalDate.now()`.
- Lỗi nghiệp vụ ném `RuntimeException` với mã lỗi trong message; không tìm thấy thì trả `null`.

Hai việc bắt buộc đã làm:

1. **Bộ test đầu-cuối.** 31 kịch bản qua `Main.handle(command)`, không test từng class: sản phẩm và giỏ hàng, từng loại
   mã, mã hết hạn, đơn chưa đủ tối thiểu, dùng mã lần hai, mã hết lượt, thanh toán thất bại, trạng thái đơn, báo cáo,
   lệnh không hợp lệ. Mỗi test tạo lại schema `test` trong PostgreSQL. Đây là characterization test (mục 9): nó chụp lại
   hành vi hiện có để giai đoạn 2 refactor không làm vỡ.
2. **Git có kỷ luật.** Mỗi tính năng một commit. Xong thì gắn tag `v1-naive`.

Những lỗi đã thấy ở bản thô (chi tiết trong `NOTES.md`):

- Không có God class, nhưng trách nhiệm dồn vào `CartService`, `OrderService.checkout` và `ShopController.handle`; mỗi
  thay đổi đụng nhiều nơi.
- Cách tính tiền giảm và luật áp mã nằm ở hai chỗ, và hai chỗ đã lệch nhau: `cart show` không kiểm tra
  `COUPON_ALREADY_USED` / `COUPON_USAGE_LIMIT_REACHED`.
- Chuỗi trạng thái và loại mã gõ tay (`"PAID"`, `"PERCENT"`), compiler không bắt được lỗi gõ sai.
- Tiền là `long` trần: không lỗi làm tròn như `double`, nhưng không có gì nói đây là VND hay chặn số âm.
- Model có setter cho mọi field; `Order` được tạo với id `0` rồi `setId`.
- Không viết được unit test cho phần tính giá vì nó cần database thật.
- Checkout không có transaction; kiểm tra rồi mới ghi nên có race condition với tồn kho và lượt dùng mã.

## Giai đoạn 1 — bước 2: yêu cầu thay đổi và nhật ký đau

Trên bản thô, làm lần lượt 13 yêu cầu thay đổi (change request, CR) dưới đây và ghi nhật ký cho từng cái. Nhật ký này là
đầu vào để chọn giải pháp ở giai đoạn 2.

Cách làm: tạo nhánh `naive-cr` từ `main` (có cả `NOTES.md`), mỗi CR giới hạn 2–3 giờ. Không xong trong thời gian đó cũng
là một dữ liệu đáng ghi. Sau khi refactor ở giai đoạn 2, bạn sẽ làm lại đúng các CR này và điền cột "Sau refactor".

Nếu muốn rút gọn, tối thiểu làm CR1, CR4, CR6, CR7, CR10: năm CR này chạm vào phần lớn các plan quan trọng.

| CR              | Yêu cầu                                                                                                                                                | Số file phải sửa (thô → sau refactor) | Thời gian, giờ (thô → sau refactor) | Bug sinh ra | Smell nhận ra |
|-----------------|--------------------------------------------------------------------------------------------------------------------------------------------------------|---------------------------------------|-------------------------------------|-------------|---------------|
| CR1             | Thêm hai loại mã: miễn phí ship, và mua 2 tặng 1                                                                                                       |                                       |                                     |             |               |
| CR2             | Khách xem giỏ (`cart show alice SALE10`) thấy được giảm giá, nhưng `checkout` lại báo `COUPON_ALREADY_USED`. Sửa cho hai nơi luôn cho cùng một kết quả |                                       |                                     |             |               |
| CR3             | Cho phép áp hai mã cùng lúc: tối đa một mã giảm tiền và một mã ship. Thứ tự áp dụng phải cố định                                                       |                                       |                                     |             |               |
| CR4             | Viết unit test cho phần tính giá, chạy không cần database                                                                                              |                                       |                                     |             |               |
| CR5             | Thêm cổng thanh toán thứ hai `QuickPay` có API khác hẳn: trả mã lỗi thay vì `boolean`, xác nhận qua callback                                           |                                       |                                     |             |               |
| CR6             | Sau khi đặt hàng, ngoài email còn gửi SMS và cộng điểm thưởng                                                                                          |                                       |                                     |             |               |
| CR7             | Cho phép hủy đơn và hoàn tiền. Chặn chuyển trạng thái sai, ví dụ hoàn tất một đơn chưa giao, giao lại một đơn đã hoàn tất                              |                                       |                                     |             |               |
| CR8             | Ghi log thời gian gọi cổng thanh toán, tự thử lại 3 lần khi lỗi mạng, cache danh mục sản phẩm                                                          |                                       |                                     |             |               |
| CR9             | Báo cáo xuất thêm JSON, ngoài CSV                                                                                                                      |                                       |                                     |             |               |
| CR10            | Thêm phương thức giao: tiêu chuẩn 30.000đ, nhanh 50.000đ, nhận tại cửa hàng 0đ. Đơn từ 500.000đ được giảm 50% phí tiêu chuẩn                           |                                       |                                     |             |               |
| CR11            | Trước checkout, kiểm tra lần lượt: còn hàng, khách không bị khóa, mỗi khách mua tối đa 5 sản phẩm đang khuyến mãi. Dừng ở lỗi đầu tiên và báo rõ lý do |                                       |                                     |             |               |
| CR12            | Thêm REST API (dùng `com.sun.net.httpserver.HttpServer` có sẵn trong JDK) chạy song song CLI, làm được mọi việc CLI làm được                           |                                       |                                     |             |               |
| CR13 (tùy chọn) | Admin chỉnh giá hàng loạt theo danh mục, và hoàn tác được thao tác vừa làm                                                                             |                                       |                                     |             |               |

Để điền cột "Smell nhận ra", tra [code-smell.md](code-smell.md), hoặc bảng "Dấu hiệu complexity và code smell" trong phần
Tra cứu của tài liệu.

<details>
<summary>Gợi ý: nỗi đau thường gặp ở mỗi CR (chỉ mở sau khi đã tự ghi)</summary>

- CR1: phải sửa `if`/`else if` theo loại mã ở cả `CartService` và `OrderService`; mã miễn phí ship còn phải chạm vào chỗ
  tính phí ship viết cứng (Shotgun Surgery). Đây là đau do vi phạm Open/Closed.
- CR2: luật áp mã được cài đặt hai lần ở hai service, và đã lệch nhau. Không có một chỗ duy nhất biết luật áp mã.
- CR3: hàm checkout dài thêm vài chục dòng `if` lồng nhau; thứ tự áp dụng bị giấu trong luồng điều khiển.
- CR4: tính giá dính với truy vấn database và `LocalDate.now()`, không tách ra để test được (vi phạm Dependency
  Inversion).
- CR5: code nghiệp vụ phải biết chi tiết của từng cổng; hai cách báo lỗi trộn lẫn nhau.
- CR6: checkout biết quá nhiều việc; một lỗi gửi SMS có thể làm hỏng cả đơn hàng.
- CR7: kiểm tra trạng thái phải thêm vào từng method; chỉ cần một nơi quên là có đơn ở trạng thái vô lý. Hủy đơn còn
  phải hoàn kho và trả lại lượt dùng mã, trong khi lượt dùng đang được suy ra bằng cách đếm đơn.
- CR8: code log và retry chen vào giữa logic nghiệp vụ, lặp lại ở mọi chỗ gọi.
- CR9: copy hàm xuất CSV rồi sửa thành JSON; phần lấy dữ liệu bị lặp.
- CR10: `if`/`else` theo phương thức giao chen vào giữa hàm checkout và cả `cart show`; quy tắc giảm phí ship lẫn với
  quy tắc mã giảm giá.
- CR11: chuỗi `if` kiểm tra dài, thứ tự gắn cứng; thêm một bước kiểm tra phải sửa hàm checkout.
- CR12: phần phân tích lệnh và ghép chuỗi trong `ShopController` không dùng lại được; luồng checkout bị gọi theo hai
  cách ở CLI và REST.
- CR13: không có chỗ nào lưu "vừa làm gì" để đảo ngược; code chỉnh giá trộn với code đọc lệnh admin.

</details>

## Giai đoạn 2: nhìn nhận vấn đề và chọn giải pháp

Giai đoạn 2 gồm 27 plan, mỗi plan là một phần kiến thức, làm trong 2–4 giờ trên nhánh `refactor` tách từ `main` (có cả
`NOTES.md`). Các plan chia thành 5 nhóm (nền tảng, SOLID, OOP và FP, design pattern, gỡ phần thừa), nhưng làm theo thứ
tự dưới đây vì plan sau dựa vào code của plan trước.

Plan được viết từ trước khi có bản thô, nên có thể nhắc tới tên class không có trong code (ví dụ `ShopService`, `Db`,
`FakePay`). Trước khi bắt đầu mỗi plan, đối chiếu phần "Chỗ áp dụng" với code thật và sửa lại cho khớp.

### Cách đi một plan

1. Đọc lại nhật ký đau của CR liên quan.
2. Đọc mục tài liệu ghi trong plan. Mở file learning của plan (cùng 7 mục với các file đã có) và viết
   mục 1 "Vấn đề", mục 2 "Khái niệm chính".
3. Refactor bằng bước nhỏ: sửa một chút, chạy test, xanh thì commit. Plan có hai phương án thì mỗi phương án một nhánh.
4. Làm lại CR trên code mới, điền cột "sau refactor" trong nhật ký.
5. Hoàn thành file learning của plan: mục 3 tới mục 7, từ "Áp dụng trong dự án" tới "Tự kiểm tra". Plan có lựa chọn OOP hay
   FP thì viết thêm một ADR trong `docs/adr/` (Architecture Decision Record: bối cảnh, các phương án, quyết định, cái
   giá).

### Thứ tự làm 27 plan

| #  | Plan                                             | Nhóm           | File plan                                                                                                        | File learning                                                            |
|----|--------------------------------------------------|----------------|------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------|
| 1  | NT1. Lưới an toàn                                | Nền tảng       | [01-NT1-luoi-an-toan.md](plans/01-NT1-luoi-an-toan.md)                                                           | [learning](learning/01-NT1-luoi-an-toan.md)                              |
| 2  | F1. Bất biến và value object                     | OOP và FP      | [02-F1-bat-bien-va-value-object.md](plans/02-F1-bat-bien-va-value-object.md)                                     | [learning](learning/02-F1-bat-bien-va-value-object.md)                   |
| 3  | S1. Single Responsibility                        | SOLID          | [03-S1-single-responsibility.md](plans/03-S1-single-responsibility.md)                                           | [learning](learning/03-S1-single-responsibility.md)                      |
| 4  | S5. Dependency Inversion                         | SOLID          | [04-S5-dependency-inversion.md](plans/04-S5-dependency-inversion.md)                                             | [learning](learning/04-S5-dependency-inversion.md)                       |
| 5  | S4. Interface Segregation                        | SOLID          | [05-S4-interface-segregation.md](plans/05-S4-interface-segregation.md)                                           | [learning](learning/05-S4-interface-segregation.md)                      |
| 6  | P2. Builder                                      | Design pattern | [06-P2-builder.md](plans/06-P2-builder.md)                                                                       | [learning](learning/06-P2-builder.md)                                    |
| 7  | F3. Hàm thuần: functional core, imperative shell | OOP và FP      | [07-F3-ham-thuan-functional-core-imperative-shell.md](plans/07-F3-ham-thuan-functional-core-imperative-shell.md) | [learning](learning/07-F3-ham-thuan-functional-core-imperative-shell.md) |
| 8  | F4. Exception hay Result                         | OOP và FP      | [08-F4-exception-hay-result.md](plans/08-F4-exception-hay-result.md)                                             | [learning](learning/08-F4-exception-hay-result.md)                       |
| 9  | S2. Open/Closed                                  | SOLID          | [09-S2-open-closed.md](plans/09-S2-open-closed.md)                                                               | [learning](learning/09-S2-open-closed.md)                                |
| 10 | P1. Factory                                      | Design pattern | [10-P1-factory.md](plans/10-P1-factory.md)                                                                       | [learning](learning/10-P1-factory.md)                                    |
| 11 | F2. Mở rộng theo kiểu hay theo thao tác          | OOP và FP      | [11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md](plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)               | [learning](learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)        |
| 12 | P4. Composite                                    | Design pattern | [12-P4-composite.md](plans/12-P4-composite.md)                                                                   | [learning](learning/12-P4-composite.md)                                  |
| 13 | P8. Specification                                | Design pattern | [13-P8-specification.md](plans/13-P8-specification.md)                                                           | [learning](learning/13-P8-specification.md)                              |
| 14 | P9. Chain of Responsibility                      | Design pattern | [14-P9-chain-of-responsibility.md](plans/14-P9-chain-of-responsibility.md)                                       | [learning](learning/14-P9-chain-of-responsibility.md)                    |
| 15 | P7. Strategy                                     | Design pattern | [15-P7-strategy.md](plans/15-P7-strategy.md)                                                                     | [learning](learning/15-P7-strategy.md)                                   |
| 16 | P3. Adapter                                      | Design pattern | [16-P3-adapter.md](plans/16-P3-adapter.md)                                                                       | [learning](learning/16-P3-adapter.md)                                    |
| 17 | S3. Liskov Substitution                          | SOLID          | [17-S3-liskov-substitution.md](plans/17-S3-liskov-substitution.md)                                               | [learning](learning/17-S3-liskov-substitution.md)                        |
| 18 | P5. Decorator                                    | Design pattern | [18-P5-decorator.md](plans/18-P5-decorator.md)                                                                   | [learning](learning/18-P5-decorator.md)                                  |
| 19 | F5. Hàm hay object                               | OOP và FP      | [19-F5-ham-hay-object.md](plans/19-F5-ham-hay-object.md)                                                         | [learning](learning/19-F5-ham-hay-object.md)                             |
| 20 | P10. State                                       | Design pattern | [20-P10-state.md](plans/20-P10-state.md)                                                                         | [learning](learning/20-P10-state.md)                                     |
| 21 | F7. Mô hình hóa trạng thái bằng kiểu             | OOP và FP      | [21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md](plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)                     | [learning](learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)           |
| 22 | P11. Observer                                    | Design pattern | [22-P11-observer.md](plans/22-P11-observer.md)                                                                   | [learning](learning/22-P11-observer.md)                                  |
| 23 | P6. Facade                                       | Design pattern | [23-P6-facade.md](plans/23-P6-facade.md)                                                                         | [learning](learning/23-P6-facade.md)                                     |
| 24 | P12. Template Method                             | Design pattern | [24-P12-template-method.md](plans/24-P12-template-method.md)                                                     | [learning](learning/24-P12-template-method.md)                           |
| 25 | F6. Biến đổi dữ liệu bằng map/filter/reduce      | OOP và FP      | [25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md](plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)       | [learning](learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)    |
| 26 | P13. Command (tùy chọn)                          | Design pattern | [26-P13-command-tuy-chon.md](plans/26-P13-command-tuy-chon.md)                                                   | [learning](learning/26-P13-command-tuy-chon.md)                          |
| 27 | Z1. Gỡ phần thừa                                 | Plan cuối      | [27-Z1-go-phan-thua.md](plans/27-Z1-go-phan-thua.md)                                                             | [learning](learning/27-Z1-go-phan-thua.md)                               |

### Các nhóm plan

**Nhóm nền tảng (1 plan)**

- [NT1. Lưới an toàn](plans/01-NT1-luoi-an-toan.md) — thứ tự 1

**Nhóm SOLID (5 plan)**

Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong
code-design-lab, và bạn đo được điều đó ở CR nào.

- [S1. Single Responsibility](plans/03-S1-single-responsibility.md) — thứ tự 3
- [S2. Open/Closed](plans/09-S2-open-closed.md) — thứ tự 9
- [S3. Liskov Substitution](plans/17-S3-liskov-substitution.md) — thứ tự 17
- [S4. Interface Segregation](plans/05-S4-interface-segregation.md) — thứ tự 5
- [S5. Dependency Inversion](plans/04-S5-dependency-inversion.md) — thứ tự 4

**Nhóm OOP và FP (7 plan)**

Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR
ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

- [F1. Bất biến và value object](plans/02-F1-bat-bien-va-value-object.md) — thứ tự 2
- [F2. Mở rộng theo kiểu hay theo thao tác](plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md) — thứ tự 11
- [F3. Hàm thuần: functional core, imperative shell](plans/07-F3-ham-thuan-functional-core-imperative-shell.md) — thứ tự
  7
- [F4. Exception hay Result](plans/08-F4-exception-hay-result.md) — thứ tự 8
- [F5. Hàm hay object](plans/19-F5-ham-hay-object.md) — thứ tự 19
- [F6. Biến đổi dữ liệu bằng map/filter/reduce](plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md) — thứ tự 25
- [F7. Mô hình hóa trạng thái bằng kiểu](plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md) — thứ tự 21

**Nhóm design pattern (13 plan)**

Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc
không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong
phần Tra cứu.

- [P1. Factory](plans/10-P1-factory.md) — thứ tự 10
- [P2. Builder](plans/06-P2-builder.md) — thứ tự 6
- [P3. Adapter](plans/16-P3-adapter.md) — thứ tự 16
- [P4. Composite](plans/12-P4-composite.md) — thứ tự 12
- [P5. Decorator](plans/18-P5-decorator.md) — thứ tự 18
- [P6. Facade](plans/23-P6-facade.md) — thứ tự 23
- [P7. Strategy](plans/15-P7-strategy.md) — thứ tự 15
- [P8. Specification](plans/13-P8-specification.md) — thứ tự 13
- [P9. Chain of Responsibility](plans/14-P9-chain-of-responsibility.md) — thứ tự 14
- [P10. State](plans/20-P10-state.md) — thứ tự 20
- [P11. Observer](plans/22-P11-observer.md) — thứ tự 22
- [P12. Template Method](plans/24-P12-template-method.md) — thứ tự 24
- [P13. Command (tùy chọn)](plans/26-P13-command-tuy-chon.md) — thứ tự 26

**Plan cuối**

- [Z1. Gỡ phần thừa](plans/27-Z1-go-phan-thua.md) — thứ tự 27

## Lịch trình gợi ý

Khoảng 17 tuần nếu dành 8 giờ mỗi tuần: 6 tuần cho giai đoạn 1, 10 tuần cho 27 plan (mỗi tuần 2–3 plan), 1 tuần tổng
kết. Tuần nào chậm thì giãn ra, nhưng giữ đúng thứ tự plan.

1. **Tuần 1–2:** giai đoạn 1, bước 1. Làm 8 tính năng, bộ test e2e, tag `v1-naive`, `NOTES.md`. ✅
2. **Tuần 3–6:** giai đoạn 1, bước 2. Làm CR1–CR13 trên nhánh `naive-cr`, điền nhật ký đau.
3. **Tuần 7:** [NT1](plans/01-NT1-luoi-an-toan.md), [F1](plans/02-F1-bat-bien-va-value-object.md).
4. **Tuần 8:** [S1](plans/03-S1-single-responsibility.md), [S5](plans/04-S5-dependency-inversion.md).
5. **Tuần
   9:** [S4](plans/05-S4-interface-segregation.md), [P2](plans/06-P2-builder.md), [F3](plans/07-F3-ham-thuan-functional-core-imperative-shell.md).
6. **Tuần
   10:** [F4](plans/08-F4-exception-hay-result.md), [S2](plans/09-S2-open-closed.md), [P1](plans/10-P1-factory.md).
7. **Tuần 11:** [F2](plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md), [P4](plans/12-P4-composite.md).
8. **Tuần
   12:** [P8](plans/13-P8-specification.md), [P9](plans/14-P9-chain-of-responsibility.md), [P7](plans/15-P7-strategy.md).
9. **Tuần 13:** [P3](plans/16-P3-adapter.md), [S3](plans/17-S3-liskov-substitution.md), [P5](plans/18-P5-decorator.md).
10. **Tuần
    14:** [F5](plans/19-F5-ham-hay-object.md), [P10](plans/20-P10-state.md), [F7](plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md).
11. **Tuần 15:** [P11](plans/22-P11-observer.md), [P6](plans/23-P6-facade.md), [P12](plans/24-P12-template-method.md).
12. **Tuần
    16:** [F6](plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md), [P13](plans/26-P13-command-tuy-chon.md), [Z1](plans/27-Z1-go-phan-thua.md).
13. **Tuần 17:** làm bài kiểm tra cuối (CR14), đối chiếu toàn bộ nhật ký trước và sau, viết bài tổng kết.

## Tiêu chí hoàn thành

Dự án xong khi bạn chứng minh được bằng số liệu rằng thiết kế mới làm thay đổi rẻ hơn, và giải thích được từng quyết
định.

- [x] Cả 13 CR (hoặc các CR đã chọn làm) đều có số liệu trước và sau trong nhật ký đau.
- [x] Cả 27 plan đều đạt dòng "Xong khi" của mình, và cả 27 file learning đều đã viết xong.
- [x] Có 7 ADR, mỗi plan F1–F7 một ADR.
- [ ] Với mỗi nguyên tắc SOLID, nói được nó làm loại thay đổi nào rẻ đi trong code-design-lab, kèm số liệu từ CR tương
  ứng.
- [ ] Với mỗi pattern đã dùng, trả lời được ba câu: nó chữa nỗi đau nào, phương án thay thế là gì, nó tốn cái gì.
- [ ] Tự review code cuối bằng "Checklist code review" trong phần Tra cứu của tài liệu.
- [x] Bài kiểm tra cuối: tự đặt một CR14 chưa từng thấy, ví dụ "flash sale giảm 30% từ 20h đến 22h". Làm nó trên bản
  refactor, ghi nhật ký như các CR khác, và chỉ ra nó chạm vào những plan nào.