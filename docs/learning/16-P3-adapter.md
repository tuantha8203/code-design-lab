# P3. Adapter

> **Plan:** [16-P3-adapter](../plans/16-P3-adapter.md) · **Nhóm:** Design pattern

**Nhớ một câu:** bọc đồ của người khác lại cho khớp với ổ cắm của mình.

## 1. Vấn đề

Cửa hàng thêm cổng thanh toán QuickPay. Code của mình chỉ muốn hỏi "trừ 300.000đ được không?", còn thư viện của họ lại
làm theo cách khác:

```java
// Kết quả KHÔNG trả về qua return, mà gọi lại qua onResult. Mã 0 là thành công, 51 là không đủ tiền.
// Ném lỗi nếu amount <= 0.
public void charge(String orderRef, long amount, Consumer<QuickPayResult> onResult)
```

Bản code đầu tiên nhét hết vào `PaymentService`:

```java
if (gatewayName.equals("quickpay")) {
    int[] resultCode = new int[1];
    quickPayClient.charge(orderRef, amount, result -> resultCode[0] = result.code());
    return resultCode[0] == 0;
}
```

Thêm cổng thứ ba là thêm một `if` nữa với một kiểu gọi khác nữa.

Còn một lỗi ẩn: `resultCode` bắt đầu bằng 0, mà 0 nghĩa là thành công. Nếu QuickPay không gọi lại, đơn vẫn bị coi là đã
trả tiền.

## 2. Khái niệm chính

### Adapter (bộ chuyển đổi)

- **Là gì:** một class đứng giữa, dịch cách gọi của bên ngoài sang interface do mình định nghĩa.
- **Ví dụ:** cục chuyển phích cắm khi đi nước ngoài. Ổ cắm và phích đều không đổi, chỉ có cục ở giữa.
- **Dễ nhầm với:** [Facade](23-P6-facade.md). Adapter **đổi hình dạng** của một thứ cho khớp interface có sẵn. Facade
  **đặt ra một cửa vào đơn giản** cho cả một nhóm thứ phức tạp.

### Interface theo nhu cầu của mình

- **Là gì:** viết interface theo thứ code của mình cần hỏi, không chép theo cách thư viện đang làm.
- **Ví dụ:** `charge(...)` trả về kết quả ngay. Không có callback, không có mã số 51.

### Callback (hàm gọi lại)

- **Là gì:** thay vì trả về kết quả, hàm nhận một hàm khác và gọi nó khi xong việc.
- **Ví dụ:** để lại số điện thoại, quán gọi lại khi có bàn.

### Adapter khác Strategy và Decorator

| Pattern | Interface | Hành vi |
| --- | --- | --- |
| Adapter | Đổi sang interface của mình | Giữ nguyên, chỉ dịch |
| [Strategy](15-P7-strategy.md) | Giữ | Mỗi object tự chứa một cách làm |
| [Decorator](18-P5-decorator.md) | Giữ | Thêm hành vi bên ngoài |

## 3. Áp dụng trong dự án

Interface của mình, ở `service/PaymentGateway.java`:

```java
public interface PaymentGateway {
    String name();
    PaymentResult charge(String paymentRef, Money amount);     // OK, DECLINED hoặc DOWN
}
```

Adapter ở `infra/QuickPayAdapter.java` (rút gọn). Đây là nơi duy nhất biết về callback và mã số:

```java
public PaymentResult charge(String paymentRef, Money amount) {
    AtomicInteger code = new AtomicInteger(NO_ANSWER);                                // bắt đầu bằng "chưa trả lời"
    client.charge(paymentRef, amount.amount(), result -> code.set(result.code()));
    return switch (code.get()) {
        case SUCCESS -> PaymentResult.OK;
        case UNAVAILABLE, NO_ANSWER -> PaymentResult.DOWN;
        default -> PaymentResult.DECLINED;
    };
}
```

Quay lại tình huống ở mục 1: `PaymentService` chỉ giữ một danh sách `PaymentGateway`, không biết cổng nào là của ai.
QuickPay không gọi lại thì kết quả là `DOWN`, không phải thành công.

Luật "đơn 0đ thì không cần trừ tiền" nằm ở `PaymentService`, không nằm trong adapter, vì đó là luật của cửa hàng và đúng
với mọi cổng.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| `if` theo tên cổng trong `PaymentService` | Ít file | Callback và mã số của từng hãng lẫn vào code của mình |
| Cho cả hệ thống dùng cách gọi của QuickPay | Không cần dịch | Cổng khác phải giả làm QuickPay |
| **Interface của mình và một adapter** | Hãng đổi thư viện chỉ sửa một file | Thêm một class để dịch |

**Chọn cách này vì:** không sửa được thư viện của họ, mà cũng không muốn nó quyết định hình dạng code của mình.

Cổng giả lập `FakePayGateway` không cần adapter: nó là code của mình nên cài thẳng interface.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** dùng thư viện hoặc dịch vụ ngoài có cách gọi khác với thứ mình cần.
- **Không nên dùng khi:** đó là code của chính mình. Sửa thẳng nó cho khớp là xong.
- **Bẫy:**
    - Để mã số hay callback của họ lọt vào interface của mình.
    - Nhét luật của cửa hàng vào adapter. Cổng nào cũng phải chép lại, và rất dễ quên.
    - Coi im lặng là thành công.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Chỗ phải chạm khi thêm cổng thứ ba | 4 | 1 class mới và 1 dòng trong `Main` |
| Số file phải sửa hoặc thêm | 4 | 8 (3 file test) |
| QuickPay không trả lời | Coi như đã trả tiền | Coi là lỗi tạm thời |

**Còn mở:** nếu chính thư viện QuickPay ném lỗi thì khách thấy `INTERNAL_ERROR`, chưa phải `PAYMENT_FAILED`.

## 7. Tự kiểm tra

**Câu 1.** `JdbcCouponRepository` dịch từ `findByCode(code)` sang câu SQL. Nó có giống adapter không?

<details>
<summary>Đáp án</summary>

Có. Nó cũng dịch từ interface của mình sang một thứ bên ngoài, ở đây là database.

</details>

**Câu 2.** Thư viện gửi SMS trả về chuỗi `"SENT"` hoặc `"ERR_42"`. Interface của mình nên trả về chuỗi đó không?

<details>
<summary>Đáp án</summary>

Không. Trả về thứ mình cần, ví dụ đúng hoặc sai. Để lộ `"ERR_42"` thì đổi nhà cung cấp là phải sửa khắp nơi.

</details>

**Câu 3.** Hai class đều do bạn viết, tên hàm khác nhau. Có nên viết adapter không?

<details>
<summary>Đáp án</summary>

Không. Đổi tên hàm cho khớp rồi dùng chung một interface.

</details>
