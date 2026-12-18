# P10. State

> **Plan:** [20-P10-state](../plans/20-P10-state.md) · **Nhóm:** Design pattern

**Nhớ một câu:** mỗi trạng thái tự biết việc nào được làm và sẽ chuyển sang đâu.

## 1. Vấn đề

Giao một đơn hai lần: `OK`. Hoàn tất một đơn chưa giao: cũng `OK`. Code chỉ ghi đè trạng thái mà không hỏi gì:

```java
public void completeOrder(long id) {
    // ... kiểm tra đơn có tồn tại ...
    orderRepository.updateStatus(id, "COMPLETED");     // đang ở trạng thái nào cũng được
}
```

Giờ thêm yêu cầu hủy đơn: chỉ hủy được đơn đã trả tiền mà chưa giao. Bản code đầu tiên chép cùng một kiểu `if` vào cả ba
hàm:

```java
if (!order.getStatus().equals("PAID")) {
    throw new RuntimeException("INVALID_STATUS");
}
```

Thêm một trạng thái mới là phải đi xem lại từng hàm, và quên một hàm thì không ai báo.

## 2. Khái niệm chính

### State machine (máy trạng thái)

- **Là gì:** danh sách các trạng thái, và từ trạng thái nào được đi sang trạng thái nào.
- **Ví dụ:** đèn giao thông: xanh → vàng → đỏ → xanh. Không có xanh → đỏ.
- **Trong dự án:** `PAID → SHIPPING → COMPLETED` và `PAID → CANCELLED`. Mọi bước khác đều bị từ chối.

### State (pattern trạng thái)

- **Là gì:** mỗi trạng thái là một object. Object đó tự trả lời việc nào được làm, và trả về trạng thái kế tiếp.
- **Ví dụ:** máy bán nước. Cùng là nút "lấy nước": đang "chưa có tiền" thì không làm gì, đang "đã có tiền" thì nhả nước.
- **Dễ nhầm với:** [Strategy](15-P7-strategy.md). Strategy do bên ngoài chọn và đứng yên. State tự chuyển sang trạng
  thái khác.

### Mặc định là từ chối

- **Là gì:** việc nào không được ghi rõ là cho phép thì bị chặn.
- **Vì sao:** quên cho phép thì người dùng báo lỗi ngay. Quên cấm thì không ai biết cho tới khi có thiệt hại.

## 3. Áp dụng trong dự án

Interface từ chối mọi việc, mỗi trạng thái chỉ ghi đè việc nó cho phép:

```java
public interface OrderState {
    String name();
    default OrderState ship()     { throw new ShopException(ErrorCode.INVALID_STATUS); }
    default OrderState complete() { throw new ShopException(ErrorCode.INVALID_STATUS); }
    default OrderState cancel()   { throw new ShopException(ErrorCode.INVALID_STATUS); }
}

public record PaidState() implements OrderState {
    public String name()       { return "PAID"; }
    public OrderState ship()   { return new ShippingState(); }
    public OrderState cancel() { return new CancelledState(); }
}

public record CompletedState() implements OrderState {       // trạng thái cuối: không cho phép gì cả
    public String name() { return "COMPLETED"; }
}
```

Quay lại tình huống ở mục 1: hoàn tất một đơn `PAID` gọi vào `complete()` mặc định, nên báo `INVALID_STATUS`.

Trạng thái chỉ trả lời "có được không, sang đâu". Hoàn tiền, cộng lại kho, gửi email là việc của
`OrderService.cancelOrder`, vì chúng cần kho dữ liệu và cổng thanh toán.

**Code hiện tại không còn các class này.** Ngay bài sau, [F7](21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md), chúng được
thay bằng một `enum`, vì bốn trạng thái chỉ khác nhau ở bước được đi.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| `if` trong từng hàm | Nhanh | Luật nằm rải ở 3 hàm, dễ quên |
| **State: mỗi trạng thái một class** | Luật của một trạng thái ở một chỗ, mặc định từ chối | 6 file cho 4 trạng thái |
| `enum` và bảng chuyển | 1 file | Chỉ hợp khi trạng thái không có cách xử lý riêng |

**Chọn cách này lúc đó vì:** muốn thử đúng pattern trên luật thật, rồi so với các cách khác ở bài sau.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** cùng một hành động mà mỗi trạng thái làm một kiểu khác nhau, và phần xử lý đủ dài.
- **Không nên dùng khi:** ít trạng thái, và chúng chỉ khác nhau ở chỗ "được đi đâu". Một cái bảng là đủ.
- **Bẫy:** nhét hoàn tiền, gửi email vào class trạng thái. Nó sẽ phải biết cả hệ thống, và rất khó test.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Hàm có `if` theo trạng thái | 3 | 0 |
| Giao hai lần, hoàn tất đơn chưa giao | Được | `INVALID_STATUS` |
| Số file phải sửa hoặc thêm | 10 | 20 (7 file test) |

**Còn mở:** hủy đơn chưa nằm trong một transaction. Nếu chương trình chết ngay sau khi hoàn tiền mà chưa kịp đổi trạng
thái, lần hủy sau sẽ gọi hoàn tiền lần nữa.

## 7. Tự kiểm tra

**Câu 1.** Vì sao `CompletedState` không có dòng luật nào mà vẫn đúng?

<details>
<summary>Đáp án</summary>

Vì interface mặc định từ chối mọi việc. Trạng thái cuối không cho phép gì nên không cần viết gì.

</details>

**Câu 2.** Người dùng chọn giao diện sáng hoặc tối trong phần cài đặt. Đây là State hay Strategy?

<details>
<summary>Đáp án</summary>

Strategy. Người dùng chọn từ bên ngoài, giao diện không tự chuyển sang cái khác.

</details>

**Câu 3.** Trình phát nhạc có ba trạng thái, và nút giữa làm việc khác hẳn nhau ở mỗi trạng thái. State hay bảng chuyển?

<details>
<summary>Đáp án</summary>

State hợp hơn. Bảng chuyển chỉ nói "sang đâu", không chứa được cách xử lý riêng của từng trạng thái.

</details>
