# P11. Observer

> **Plan:** [22-P11-observer](../plans/22-P11-observer.md) · **Nhóm:** Design pattern

**Nhớ một câu:** bên phát chỉ nói "chuyện này vừa xảy ra", ai quan tâm thì tự nghe.

## 1. Vấn đề

Đặt hàng xong phải cộng điểm thưởng, gửi email, gửi SMS. Bản code đầu tiên viết hết vào cuối `checkout`:

```java
customerRepository.addPoints(customer, total / 10000);
try {
    emailService.sendOrderConfirmation(customer, orderId, total);
} catch (RuntimeException e) {
    System.err.println("[LOG] gửi email thất bại ...");
}
try {
    smsService.sendOrderConfirmation(customer, orderId, total);
} catch (RuntimeException e) {
    System.err.println("[LOG] gửi SMS thất bại ...");
}
```

Thêm kênh thứ tư là sửa 6 chỗ. Và nếu quên một `try / catch`: tiền đã trừ, đơn đã lưu, gửi email hỏng, khách thấy
`ERROR` rồi đặt lại lần nữa.

## 2. Khái niệm chính

### Observer (người quan sát)

- **Là gì:** bên phát giữ một danh sách người nghe. Có chuyện thì báo cho từng người, không cần biết họ là ai và làm gì.
- **Ví dụ:** đăng ký kênh YouTube. Người làm video chỉ bấm đăng, không gọi điện cho từng người xem.

### Sự kiện (event)

- **Là gì:** một object kể lại chuyện **vừa xảy ra**, nên tên ở thì quá khứ: `OrderPlaced`, `OrderCancelled`.
- **Dễ nhầm với:** mệnh lệnh. `SendEmail` là bảo ai đó làm một việc. `OrderPlaced` chỉ báo tin, ai làm gì là chuyện của
  họ.

### Người nghe (listener)

- **Là gì:** class nhận sự kiện và làm đúng một việc phụ.

### Việc chính và việc phụ

- **Câu hỏi để phân biệt:** việc này hỏng mà đơn vẫn báo `OK` thì có chấp nhận được không?

| Việc | Hỏng mà vẫn báo `OK`? | Đặt ở đâu |
| --- | --- | --- |
| Trừ tiền, lưu đơn, trừ kho | Không được | Trong `checkout` |
| Điểm thưởng, email, SMS | Được | Người nghe |

## 3. Áp dụng trong dự án

```java
public sealed interface OrderEvent {                        // service/OrderEvent.java
    Order order();
    record OrderPlaced(Order order) implements OrderEvent { }
    record OrderCancelled(Order order) implements OrderEvent { }
}

public interface OrderEventListener {
    void on(OrderEvent event);
}
```

`OrderEvents` gọi từng người, và giữ để lỗi của người này không ảnh hưởng người khác (rút gọn):

```java
public void publish(OrderEvent event) {
    for (OrderEventListener listener : listeners) {
        try {
            listener.on(event);
        } catch (RuntimeException e) {
            LOG.log(ERROR, ..., e);                         // đơn đã xong, không để lỗi bay ra cho khách
        }
    }
}
```

`checkout` chỉ còn một dòng ở cuối: `events.publish(new OrderEvent.OrderPlaced(savedOrder))`. Danh sách người nghe nằm
trong `Main`.

Quay lại tình huống ở mục 1: thêm kênh thứ tư là thêm một class và một phần tử trong danh sách. `try / catch` chỉ có một
chỗ nên không quên được.

**Nhắc việc khi hủy đơn:** người nghe dùng `switch` không có `default`, nên phải trả lời cho cả hai sự kiện:

```java
long change = switch (event) {
    case OrderEvent.OrderPlaced _ -> points;
    case OrderEvent.OrderCancelled _ -> -points;            // xóa dòng này là không biên dịch được
};
```

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Gọi thẳng trong `checkout` | Đọc một chỗ thấy hết | Thêm kênh phải sửa `checkout`, dễ quên `try / catch` |
| **Danh sách người nghe, chạy ngay tại chỗ** | `checkout` không đổi khi thêm việc phụ | Phải mở `Main` mới biết có những ai nghe |
| Lưu sự kiện vào database rồi xử lý sau | Hỏng thì chạy lại được | Cần thêm bảng và một tiến trình chạy nền |

**Chọn cách này vì:** việc phụ còn được thêm, và mất một email thì chưa đáng để dựng cả hệ thống chạy nền.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** sau một chuyện có nhiều việc phụ, độc lập với nhau, và còn thêm nữa.
- **Không nên dùng khi:** chỉ có một bên nghe, hoặc thứ tự giữa các việc là quan trọng. Gọi thẳng rõ hơn.
- **Bẫy:**
    - Đưa việc chính thành người nghe: trừ kho hỏng mà đơn vẫn báo thành công.
    - Phát đi dữ liệu cũ: báo "đã hủy" nhưng object đơn bên trong vẫn ghi `PAID`.
    - Người nghe này âm thầm cần người nghe kia chạy trước.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Dòng đổi trong `OrderService` | +20 -6 | 0 |
| Chỗ phải chạm khi thêm kênh thứ tư | 6 | 2 |
| Số file phải sửa hoặc thêm | 9 | 15 (2 file test) |
| Bug sinh ra khi làm | 0 | 1, test bắt được |

**Còn mở:**

- Người nghe hỏng thì chỉ có một dòng log, không tự chạy lại.
- Hủy một đơn có từ trước khi có điểm thưởng thì khách bị trừ số điểm chưa từng được cộng.

## 7. Tự kiểm tra

**Câu 1.** Có nên đưa việc "trừ kho" thành người nghe của `OrderPlaced` không?

<details>
<summary>Đáp án</summary>

Không. Trừ kho hỏng mà đơn vẫn `OK` thì cửa hàng bán thứ không còn. Nó phải nằm trong `checkout`.

</details>

**Câu 2.** Vì sao đặt tên là `OrderPlaced` mà không phải `SendOrderEmail`?

<details>
<summary>Đáp án</summary>

Vì sự kiện kể chuyện đã xảy ra. Đặt tên theo việc phải làm thì bên phát lại biết và quyết định ai làm gì, đúng thứ muốn
tránh.

</details>

**Câu 3.** Đọc `checkout` xong vẫn không biết email được gửi ở đâu. Đó có phải điểm yếu không?

<details>
<summary>Đáp án</summary>

Phải, đó là cái giá của pattern này. Bù lại bằng cách để cả danh sách người nghe ở một chỗ duy nhất là `Main`.

</details>
