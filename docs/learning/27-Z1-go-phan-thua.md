# Z1. Gỡ phần thừa

> **Plan:** [27-Z1-go-phan-thua](../plans/27-Z1-go-phan-thua.md) · **Nhóm:** Gỡ phần thừa

**Nhớ một câu:** mỗi lớp trừu tượng phải trả lời được "mày đang chữa nỗi đau nào?", không trả lời được thì gỡ.

## 1. Vấn đề

Sau 26 bài, dự án có 119 file và 18 interface. Trong đó có file này:

```java
public interface OrderHistory {
    int countByCustomer(String customer);
}
```

Một hàm, một class cài đặt, một nơi dùng. Người đọc gặp `OrderHistory` thì phải mở file, tìm class cài nó, rồi mới biết
nó chỉ đếm số đơn của khách. Ba bước nhảy cho một câu hỏi.

Còn `Product` thì có bốn hàm `set...` mà không ai gọi. Chúng làm người đọc tưởng sản phẩm có thể bị sửa ở đâu đó.

## 2. Khái niệm chính

### Over-engineering (làm quá tay)

- **Là gì:** thêm cấu trúc cho một nhu cầu chưa có.
- **Ví dụ:** xây bãi đỗ xe 5 tầng cho tiệm tạp hóa có hai khách một ngày.

### Độ phức tạp vốn có và độ phức tạp tự thêm

- **Vốn có (essential):** do bài toán đòi hỏi. Luật khuyến mãi có bốn điều kiện thì code phải có bốn điều kiện.
- **Tự thêm (accidental):** do cách làm của mình. Interface chỉ có một bản và không ai cần thay là loại này.

### Abstraction (lớp trừu tượng)

- **Là gì:** che chi tiết sau một cái tên: interface, lớp bọc, hàm chung.
- **Cái giá:** thêm một file để mở và một bước nhảy khi đọc. Nó phải làm cho một thay đổi nào đó rẻ đi thì mới đáng.

### Code chết

- **Là gì:** code không ai gọi, cột không ai đọc.
- **Vì sao hại:** người đọc không biết là nó chết, nên vẫn phải tính tới nó.

### YAGNI (You Aren't Gonna Need It)

- **Là gì:** chưa cần thì đừng làm. Không thêm vào luôn rẻ hơn gỡ ra.

## 3. Áp dụng trong dự án

`FirstOrderLimitRule` nhận thẳng một hàm, không cần interface riêng:

```java
public FirstOrderLimitRule(ToIntFunction<String> orderCountOf) { ... }      // tên khách → số đơn

new FirstOrderLimitRule(orderRepository::countByCustomer);                  // trong Main
new FirstOrderLimitRule(customer -> 0);                                     // trong test
```

Quay lại mục 1: `OrderHistory` biến mất, luật vẫn không biết gì về database, và test không cần class giả.

Những thứ khác cũng được gỡ:

- Các hàm `set...` của `Product`. Nhờ vậy `Product` thành bất biến, và việc cache dùng chung một object mới thật sự an
  toàn.
- Cột `orders.coupon_code` không còn ai đọc. Migration tự dừng nếu còn mã chưa được chép sang bảng mới, để không mất dữ
  liệu.

**Không phải thứ gì ít dùng cũng gỡ.** `CustomerRepository` cũng chỉ có một class cài đặt, nhưng có bốn hàm đi cùng
nhau, ba nơi dùng, và nó ngăn luật nghiệp vụ dính vào database. Thay bằng hàm thì phải truyền lẻ từng cái.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Để nguyên | Không rủi ro | Người đọc trả giá mỗi ngày |
| Gỡ mọi interface chỉ có một bản | Luật đơn giản | Gỡ nhầm cả thứ đang giữ nghiệp vụ tách khỏi database |
| **Hỏi từng thứ: đang chữa nỗi đau nào?** | Gỡ đúng thứ thừa | Phải xem từng cái |

**Chọn cách này vì:** số bản cài đặt chỉ giúp tìm ra ứng viên, không đủ để kết luận.

## 5. Khi nào dùng, khi nào không

- **Nên gỡ khi:** không gắn với nỗi đau nào, không ai gọi, hoặc có cách nhẹ hơn giữ được cùng lợi ích.
- **Không nên gỡ khi:** chỉ vì lúc đầu đọc thấy khó, trong khi nó đang chữa một vấn đề có thật.
- **Bẫy:** gỡ khi chưa có test. Phải có lưới an toàn ([NT1](01-NT1-luoi-an-toan.md)) mới biết hành vi không đổi.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số file code chính | 119 | 118 |
| Số interface | 18 | 17 |
| Field sửa được của `Product` | 5 | 0 |
| Cột không ai dùng trong `orders` | 1 | 0 |

Phần thừa ít, vì nhiều thứ đã bị từ chối từ trước: `CheckoutService`, Template Method cho việc xuất file,
`interface Command`, và các class trạng thái.

**Còn mở:** `checkout` và `cancelOrder` chưa có transaction. Đây là rủi ro lớn nhất còn lại, và là thứ **thiếu**, không
phải thừa.

## 7. Tự kiểm tra

**Câu 1.** `interface EmailSender` có một class `SmtpEmailSender`, và test dùng một bản giả. Có thừa không?

<details>
<summary>Đáp án</summary>

Không. Tính cả bản giả là hai bản, và nhờ nó mà test không gửi email thật.

</details>

**Câu 2.** Đồng nghiệp muốn thêm `interface PdfExporter` vì "sau này có thể có nhiều loại PDF". Bạn trả lời sao?

<details>
<summary>Đáp án</summary>

Chưa cần. Khi có loại thứ hai thật thì tách cũng nhanh, và lúc đó mới biết interface cần hình dạng nào.

</details>

**Câu 3.** Vì sao code chết không ai gọi mà vẫn có hại?

<details>
<summary>Đáp án</summary>

Người đọc phải mất công xác minh là nó chết. Và nó gây hiểu nhầm, như bốn hàm `set...` làm tưởng `Product` sửa được.

</details>
