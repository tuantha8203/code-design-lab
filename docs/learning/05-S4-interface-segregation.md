# S4. Interface Segregation

> **Plan:** [05-S4-interface-segregation](../plans/05-S4-interface-segregation.md) · **Nhóm:** SOLID

**Nhớ một câu:** đừng bắt ai nhận những hàm mà họ không gọi.

## 1. Vấn đề

Viết bản giả của kho đơn hàng để test `checkout`. `checkout` không dùng báo cáo, nhưng vẫn phải viết ba hàm này cho đủ
interface:

```java
class InMemoryOrderRepository implements OrderRepository {
    // ...
    public long[] sumRevenueOn(LocalDate date) {
        throw new UnsupportedOperationException();
    }
    public List<String[]> topProducts(int limit) {
        throw new UnsupportedOperationException();
    }
    public List<String[]> discountsByCoupon() {
        throw new UnsupportedOperationException();
    }
}
```

`OrderRepository` có 10 hàm, phục vụ ba bên không liên quan gì tới nhau. Hậu quả:

- Thêm một báo cáo mới là phải sửa class giả dùng để test việc đặt hàng.
- Nhìn constructor của `PricingService` thấy nó nhận `OrderRepository`, tưởng nó tạo và sửa đơn. Thật ra nó chỉ đếm số
  lượt dùng mã.

## 2. Khái niệm chính

### Interface Segregation Principle, ISP (nguyên tắc chia nhỏ interface)

- **Là gì:** bên dùng không nên phải phụ thuộc vào hàm mà nó không gọi. Interface rộng thì chia theo từng bên dùng.
- **Ví dụ:** thực đơn nhà hàng có trang riêng cho món chay. Người ăn chay không phải đọc cả cuốn.
- **Dễ nhầm với:** Single Responsibility. Nguyên tắc đó nhìn từ phía **người sửa** class: có mấy lý do để sửa? ISP nhìn
  từ phía **người gọi**: có bị ép nhận thứ thừa không?

### Bên dùng (client)

- **Là gì:** class gọi các hàm của interface. ISP chia theo bên dùng, không chia theo chủ đề nghe có vẻ hợp lý.
- **Cách tìm:** lập bảng xem ai gọi hàm nào. Ở đây ba nhóm không trùng nhau hàm nào:

| Bên dùng | Hàm nó gọi |
| --- | --- |
| `PricingService` | `countByCoupon`, `countByCustomerAndCoupon` |
| `OrderService` | `insert`, `insertLine`, `findById`, `updateStatus` |
| `ReportService` | `sumRevenueOn`, `topProducts`, `discountsByCoupon`, `findAll` |

### Chia interface không phải chia class

- **Là gì:** một class cài được nhiều interface. Câu SQL vẫn ở một chỗ, chỉ có cách nhìn từ bên ngoài là nhỏ lại.
- **Ví dụ:** một người vừa là nhân viên vừa là phụ huynh. Công ty và trường học mỗi bên chỉ biết một vai.

## 3. Áp dụng trong dự án

Interface 10 hàm thành ba cái, nằm ở package `repository`:

```java
public interface CouponUsage {          // cho PricingService
    int countByCoupon(CouponCode couponCode);
    int countByCustomerAndCoupon(String customer, CouponCode couponCode);
}

public interface OrderRepository { ... }  // cho OrderService: lưu, đọc, đổi trạng thái
public interface ReportQueries { ... }    // cho ReportService: số liệu báo cáo
```

Class SQL vẫn là một, và `Main` đưa cùng một object cho cả ba bên:

```java
public class JdbcOrderRepository implements OrderRepository, CouponUsage, ReportQueries { ... }

JdbcOrderRepository orders = new JdbcOrderRepository(database);
new PricingService(couponRepository, orders, clock);   // chỉ thấy CouponUsage
new ReportService(orders);                             // chỉ thấy ReportQueries
```

Quay lại tình huống ở mục 1: class giả không cài `ReportQueries` nữa, nên ba hàm ném lỗi biến mất. Thêm báo cáo mới
không đụng tới test đặt hàng.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Giữ một interface 10 hàm | Ít file | Ai cũng nhận hàm thừa, class giả phải viết cho đủ |
| Mỗi hàm một interface | Không ai nhận thừa | Một service phải nhận cả chục tham số |
| **Một interface cho mỗi bên dùng** | Vừa đủ cho từng bên | Thêm 2 file |

**Chọn cách này vì:** bảng ở mục 2 cho thấy đúng ba nhóm, tách theo đó thì bên nào cũng dùng hết những gì nó nhận.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** phải viết hàm chỉ để ném `UnsupportedOperationException`, hoặc sửa một hàm làm ảnh hưởng tới class
  không dùng nó.
- **Không nên dùng khi:** chưa thấy đau. `OrderService` không dùng hết các hàm của `CartRepository`, nhưng chưa ai phải
  viết hàm thừa vì chuyện đó, nên để yên.
- **Bẫy:** chia vụn tới mức phải mở năm file mới hiểu một việc.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Hàm về đơn hàng mà `PricingService` phải nhận (dùng 2) | 10 | 2 |
| Hàm giả chỉ để ném lỗi | 3 | 0 |
| Class giả phải sửa khi thêm một báo cáo | 1 | 0 |
| Số interface trong `repository/` | 4 | 6 |

Lợi ích ở đây nhỏ vì dự án nhỏ: class giả chỉ ngắn đi 17 dòng.

**Còn mở:** phần xuất đơn hàng chỉ cần `findAll` mà vẫn phải nhận cả `ReportQueries`.

## 7. Tự kiểm tra

**Câu 1.** `interface Printer { print(); scan(); fax(); }`, máy in của bạn chỉ in được. Dấu hiệu nào cho thấy interface
quá rộng?

<details>
<summary>Đáp án</summary>

Hàm `scan()` và `fax()` của nó phải ném lỗi hoặc để trống. Nên tách thành `Printer`, `Scanner`, `Fax`.

</details>

**Câu 2.** Chia interface rồi có phải chia luôn class SQL không?

<details>
<summary>Đáp án</summary>

Không. Một class cài nhiều interface được. Chỉ chia class khi chính nó có nhiều lý do để sửa.

</details>

**Câu 3.** ISP khác Single Responsibility ở đâu?

<details>
<summary>Đáp án</summary>

ISP đứng ở phía người gọi và hỏi "tôi có nhận hàm thừa không?". Single Responsibility đứng ở phía class và hỏi "có mấy
nhóm người yêu cầu sửa tôi?".

</details>
