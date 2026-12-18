# S5. Dependency Inversion

> **Plan:** [04-S5-dependency-inversion](../plans/04-S5-dependency-inversion.md) · **Nhóm:** SOLID

**Nhớ một câu:** luật nghiệp vụ không được biết tới database; nó chỉ nói "tôi cần gì", và database phải làm theo.

## 1. Vấn đề

Muốn kiểm tra một luật đơn giản, "mã hết hạn thì bị từ chối", phải bật Docker, chạy PostgreSQL, tạo bảng, thêm sản phẩm,
thêm mã.

```java
public class PricingService {
    private final CouponRepository couponRepository;   // class chứa câu SQL của PostgreSQL

    // ...
    if (LocalDate.now().isAfter(coupon.getExpiresOn())) {   // tự hỏi đồng hồ của máy
        throw new RuntimeException("COUPON_EXPIRED");
    }
}
```

`PricingService` gắn chặt với hai thứ bên ngoài:

- **Database:** `CouponRepository` là class chạy SQL thật, không thay bằng thứ khác được.
- **Đồng hồ:** test "mã hết hạn hôm nay vẫn dùng được" có thể đỏ nếu chạy đúng lúc nửa đêm.

Email cũng vậy: nó chỉ in ra màn hình, nên không test nào biết có gửi hay không.

## 2. Khái niệm chính

### Nghiệp vụ và hạ tầng

- **Nghiệp vụ:** luật của cửa hàng. Đổi sang database khác thì luật vẫn vậy. Ví dụ: mã hết hạn thì không dùng được.
- **Hạ tầng:** công cụ để chương trình chạy được: database, đồng hồ, email, mạng.

### Dependency Inversion Principle, DIP (nguyên tắc đảo chiều phụ thuộc)

- **Là gì:** nghiệp vụ không phụ thuộc hạ tầng. Nghiệp vụ viết một interface nói nó cần gì, hạ tầng viết class làm theo
  interface đó.
- **"Đảo chiều" là đảo cái gì:** trước đây `PricingService` phải biết class của PostgreSQL. Giờ class của PostgreSQL
  phải theo interface do phía nghiệp vụ đặt ra.
- **Ví dụ:** bạn đặt ra chuẩn ổ cắm, hãng nào muốn bán đồ cho bạn thì làm phích theo chuẩn đó.

### Dependency Injection, DI (truyền đồ từ ngoài vào)

- **Là gì:** một class không tự `new` thứ nó cần, mà nhận qua constructor.
- **Ví dụ:** `new PricingService(couponRepository, couponUsage, clock)`.
- **Dễ nhầm với:** DIP. Truyền vào một class PostgreSQL cụ thể thì vẫn là DI, nhưng chưa phải DIP, vì vẫn không thay
  được. Code cũ ở đây đúng là như vậy.

### Repository (kho dữ liệu)

- **Là gì:** interface để lấy và lưu dữ liệu mà không nói dữ liệu nằm ở đâu.
- **Ví dụ:** `couponRepository.findByCode(code)`. Bên gọi không biết đằng sau là SQL hay một `Map` trong bộ nhớ.

### Composition root (gốc lắp ráp)

- **Là gì:** nơi duy nhất chọn class cụ thể và lắp các object lại với nhau. *Composition* là lắp ghép, *root* là gốc,
  nơi chương trình bắt đầu.
- **Vì sao cần:** luôn phải có ai đó viết `new JdbcCouponRepository(...)`. Dồn việc đó về một chỗ thì các class khác
  không cần biết.
- **Trong dự án:** constructor của `Main`.

Ba từ hay bị lẫn, gom lại như sau:

| Từ | Trả lời câu hỏi |
| --- | --- |
| DIP | Service được biết tới cái gì? Chỉ interface |
| DI | Đồ vào service bằng đường nào? Qua constructor |
| Composition root | Ai chọn bản cụ thể? Một nơi duy nhất |

## 3. Áp dụng trong dự án

Interface nằm ở package `repository`, không có chữ nào về SQL:

```java
public interface CouponRepository {
    void insert(Coupon coupon);
    Optional<Coupon> findByCode(CouponCode code);
}
```

Class cụ thể nằm ở package `infra`, và chỉ `Main` biết tới nó:

```java
// Main, lúc chạy thật
CouponRepository couponRepository = new JdbcCouponRepository(database);
PricingService pricingService = new PricingService(couponRepository, orderRepository, Clock.systemDefaultZone());

// Test, lắp cùng class đó với đồ khác
PricingService pricing = new PricingService(new InMemoryCouponRepository(), orders, fixedClock);
```

Quay lại tình huống ở mục 1: test "mã hết hạn" giờ thêm một mã vào bộ nhớ, đưa vào một đồng hồ đứng yên ở ngày
15/06/2026, rồi gọi hàm. Không cần Docker, và chạy lúc nửa đêm cũng ra cùng kết quả.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Giữ nguyên, test qua database thật | Không thêm file nào | Test chậm, cần Docker, không điều khiển được ngày |
| Cho class giả kế thừa class SQL rồi ghi đè hàm | Không cần interface | Quên ghi đè một hàm thì lúc chạy mới lỗi |
| **Interface ở phía nghiệp vụ, class SQL ở `infra`** | Thay được, thiếu hàm là không biên dịch | Thêm file, muốn xem code SQL phải nhảy thêm một bước |

**Chọn cách này vì:** đã có hai bản thật sự cần dùng: bản PostgreSQL khi chạy và bản trong bộ nhớ khi test.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** luật nghiệp vụ đang gọi thẳng database, mạng, đồng hồ hoặc thư viện ngoài.
- **Không nên dùng khi:** class chỉ có một bản và test cũng không cần thay nó. `CartService` không có interface riêng vì
  lý do này.
- **Bẫy:**
    - Interface để lộ thứ của database, ví dụ hàm nhận `Connection` hoặc ném `SQLException`. Nghiệp vụ vẫn dính vào hạ
      tầng.
    - Bản trong bộ nhớ cư xử khác bản thật: test xanh mà chạy thật thì sai. Vẫn phải giữ vài test chạy với database
      thật.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Test cho luật mã, tính tiền và `checkout` không cần Docker | 0 | 14 |
| Kiểm tra được "có gửi email không" | Không | Có |
| `service` phụ thuộc class JDBC | Có | Không |

**Còn mở:** chỉ bản giả của kho mã giảm giá được kiểm tra là cư xử giống bản thật. Giỏ hàng, sản phẩm và đơn hàng thì
chưa, xem [S3](17-S3-liskov-substitution.md).

## 7. Tự kiểm tra

**Câu 1.** `class OrderService { OrderService(PostgresOrderRepository repo) }` có phải DI không? Có phải DIP không?

<details>
<summary>Đáp án</summary>

Là DI, vì nhận qua constructor. Không phải DIP, vì `OrderService` vẫn biết class của PostgreSQL và không thay được.

</details>

**Câu 2.** Vì sao `LocalDate.now()` viết trong luật nghiệp vụ lại là vấn đề?

<details>
<summary>Đáp án</summary>

Nó là một đầu vào ẩn. Nhìn chữ ký hàm không thấy, test không điều khiển được, và cùng tham số mà hôm sau ra kết quả
khác.

</details>

**Câu 3.** Interface nên đặt ở package của nghiệp vụ hay của hạ tầng?

<details>
<summary>Đáp án</summary>

Của nghiệp vụ, vì nghiệp vụ là bên đặt ra yêu cầu. Đặt ở hạ tầng thì nghiệp vụ lại phải import hạ tầng.

</details>

**Câu 4.** Có nên tạo interface cho mọi class không?

<details>
<summary>Đáp án</summary>

Không. Chỉ khi có ít nhất hai bản thật sự cần, tính cả bản dùng trong test. Còn lại chỉ thêm file phải mở khi đọc.

</details>
