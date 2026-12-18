# Learning — S5. Dependency Inversion

> **Plan:** [../plans/04-S5-dependency-inversion.md](../plans/04-S5-dependency-inversion.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Nghiệp vụ không phụ thuộc hạ tầng; cả hai phụ thuộc một abstraction do phía nghiệp vụ định nghĩa. Đi kèm: dependency injection qua constructor, composition root, Repository.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** luật nghiệp vụ không phụ thuộc vào công cụ (database, đồng hồ, email). Nghiệp vụ định nghĩa interface nói
  "tôi cần gì", hạ tầng viết class làm theo interface đó.
    - "Đảo ngược" là đảo chiều phụ thuộc: trước đây nghiệp vụ chạy theo class của database, giờ class của database phải
      theo interface của nghiệp vụ.
    - Khác với dependency injection. DI là truyền đồ từ ngoài vào qua constructor. Truyền vào một class PostgreSQL cụ thể
      thì vẫn là DI, nhưng chưa phải DIP.
    - Composition root là nơi duy nhất chọn bản cụ thể và ghép mọi thứ lại. Ở đây là `Main`.
- **Nó làm loại thay đổi nào rẻ đi:** thay công cụ mà không đụng luật nghiệp vụ.
    - Viết test cho luật mã: thay database bằng bản trong bộ nhớ, không cần bật Docker.
    - Test theo ngày: đưa vào một đồng hồ đứng yên, kết quả không đổi theo ngày chạy.
    - Đổi cách gửi thông báo: thêm một class mới và sửa `Main`.
- **Bẫy khi dùng quá đà:**
    - Tạo interface cho mọi class. Chỉ đáng tạo khi có ít nhất hai bản thật sự cần, tính cả bản dùng cho test. Nếu không
      thì chỉ thêm một file phải mở khi đọc code.
    - Interface chép y nguyên class JDBC, kể cả thứ chỉ database mới hiểu (`Connection`, `SQLException`). Khi đó nghiệp vụ
      vẫn phụ thuộc hạ tầng, chỉ qua thêm một lớp.
    - Bản in-memory cư xử khác bản thật: unit test xanh nhưng chạy thật lại sai. Vì vậy vẫn phải giữ test e2e.

### Ba khái niệm đi cùng nhau

| Khái niệm | Trả lời câu hỏi | Trong code |
| --- | --- | --- |
| DIP | Service được biết tới cái gì? Chỉ interface | `PricingService` biết `CouponRepository`, không biết `JdbcCouponRepository` |
| DI | Đồ vào service bằng đường nào? Truyền qua constructor | `new PricingService(couponRepository, orderRepository, clock)` |
| Composition root | Ai chọn bản cụ thể và lắp lại? Một nơi duy nhất | Constructor của `Main` |

**Composition root** dịch sát là "gốc lắp ráp". *Composition* là lắp các object lại với nhau. *Root* là gốc: chương trình
bắt đầu từ đây, và mọi object khác đều được tạo ra từ đây.

```java
CouponRepository couponRepository = new JdbcCouponRepository(database);                              // chọn bản cụ thể
PricingService pricingService = new PricingService(couponRepository, orderRepository, clock);       // lắp vào
```

Luôn phải có ai đó viết `new JdbcCouponRepository`. Nếu service tự viết thì nó lại dính vào PostgreSQL, và interface thành
vô ích. Dồn việc đó về `Main` thì các class còn lại không cần biết. Test là một nơi lắp khác: cùng `PricingService` đó,
nhưng lắp với `InMemoryCouponRepository` và đồng hồ đứng yên.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file code chính phải sửa khi làm CR4 | 1 | 0 |
| Số file test mới khi làm CR4 | 1 | 7 (5 class giả dùng lại được, 2 class test) |
| Thời gian làm CR4 (giờ) | không đo | không đo |
| Bug sinh ra khi làm CR4 | 0 | 0 |
| Unit test cho luật mã và tính tiền | 0 | 10 |
| Unit test cho `checkout` | 0 | 4 |
| Chạy được khi tắt Docker | 31 test | 45 test |
| Kiểm tra được "có gửi email không" | Không | Có |
| `service` phụ thuộc `java.sql` hoặc class JDBC | Có, qua class JDBC | Không |

## Điều học được (sau khi refactor)

- **DI chưa phải là DIP.** Trước đây repository cũng được truyền qua constructor, nhưng thứ truyền vào là class PostgreSQL,
  nên vẫn không thay được khi test.
- **Đồng hồ cũng là hạ tầng.** `LocalDate.now()` là một đầu vào ẩn. Đưa `Clock` vào thì test luôn sống ở ngày 15/06/2026.
- **Interface giúp compiler canh class giả.** Ở bản thô, class giả quên override thì `NullPointerException` lúc chạy. Giờ
  thiếu method là không biên dịch được.
- **`Main` phình ra là đúng chỗ.** Mọi quyết định "dùng bản nào" dồn về một nơi, các class khác không cần biết.
- **Unit test không thay được test e2e.** Bản in-memory do mình viết, nên có thể cư xử khác PostgreSQL mà unit test vẫn
  xanh.

## Câu hỏi còn mở

- `InMemoryOrderRepository` phải có 3 method báo cáo chỉ để ném `UnsupportedOperationException`. Tách interface theo người
  dùng có hết không? (S4)
- Làm sao chắc bản in-memory và bản JDBC cư xử giống nhau? (S3)
- Phần tính giá vẫn cần 2 class giả. Nếu nó chỉ nhận dữ liệu và trả kết quả thì có còn cần class giả nào không? (F3)
