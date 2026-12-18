# P5. Decorator

> **Plan:** [18-P5-decorator](../plans/18-P5-decorator.md) · **Nhóm:** Design pattern

**Nhớ một câu:** muốn thêm việc quanh một lời gọi thì bọc thêm một lớp, đừng sửa thứ bên trong.

## 1. Vấn đề

Yêu cầu mới: ghi log mỗi lần gọi cổng thanh toán, và tự thử lại khi cổng lỗi tạm thời. Bản code đầu tiên viết hết vào
`PaymentService`:

```java
for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
    String result = attempt(gatewayName, amount, orderRef);                         // gọi cổng
    callLog.add(kind + " " + gatewayName + " attempt=" + attempt + " " + result);   // ghi log
    if (result.equals("OK")) { return true; }
    if (result.equals("DECLINED")) { return false; }
}                                                                                   // thử lại
```

Ba việc khác nhau quấn vào một vòng lặp. Gửi SMS cũng cần log và thử lại, thế là vòng lặp được chép thêm một bản. Đây là
yêu cầu phải sửa nhiều chỗ nhất trong 13 yêu cầu: 35 chỗ.

## 2. Khái niệm chính

### Decorator (lớp bọc)

- **Là gì:** một class bọc quanh một object **cùng interface** với nó, làm thêm việc rồi gọi object bên trong.
- **Ví dụ:** mặc áo mưa ngoài áo khoác. Vẫn là bạn, chỉ thêm khả năng chống nước, và cởi ra lúc nào cũng được.
- **Hệ quả:** người gọi không biết có lớp bọc, object bên trong cũng không biết.
- **Dễ nhầm với:** [Adapter](16-P3-adapter.md). Adapter đổi interface, giữ hành vi. Decorator giữ interface, thêm hành
  vi.

### Bọc nhiều lớp

- **Là gì:** lớp bọc cũng có cùng interface, nên lại bọc tiếp được: `Retrying(Logging(cổng))`.
- **Thứ tự có ý nghĩa:**

| Cách bọc | Cổng lỗi 2 lần rồi thành công thì log ghi |
| --- | --- |
| `Retrying(Logging(cổng))` | 3 dòng, mỗi lần thử một dòng |
| `Logging(Retrying(cổng))` | 1 dòng, chỉ kết quả cuối |

### Cache (bộ nhớ đệm)

- **Là gì:** nhớ lại kết quả đã đọc để lần sau khỏi đọc lại. Cũng làm được bằng một lớp bọc.
- **Điều kiện:** mọi lần **ghi** phải đi qua lớp đó để nó xóa giá trị cũ. Sót một hàm ghi là đọc ra dữ liệu sai.

### Idempotent (làm lại không đổi kết quả)

- **Là gì:** làm một lần hay nhiều lần thì kết quả như nhau. Chỉ việc như vậy mới thử lại được an toàn.
- **Ví dụ:** "đặt đèn thành bật" thì làm lại được. "Trừ 300.000đ" thì không, trừ khi cổng nhận ra đây vẫn là lần trước
  nhờ cùng một mã thanh toán.

## 3. Áp dụng trong dự án

Lớp thử lại, ở `infra/RetryingPaymentGateway.java`:

```java
public class RetryingPaymentGateway implements PaymentGateway {
    private final PaymentGateway inner;        // bên trong là gì cũng được, miễn cùng interface

    public String name() { return inner.name(); }

    public PaymentResult charge(String paymentRef, Money amount) {
        return Retry.whileFailing(result -> result == PaymentResult.DOWN, () -> inner.charge(paymentRef, amount));
    }
}
```

Các lớp được ghép trong `Main`:

```java
new RetryingPaymentGateway(new LoggingPaymentGateway(gateway, callLog));
new CachingProductRepository(new CountingProductRepository(new JdbcProductRepository(database), productQueryStats));
```

Quay lại tình huống ở mục 1: log, thử lại và gọi cổng giờ là ba class, mỗi class một việc. `PaymentService`, `checkout`
và hai cổng thanh toán không có dòng log hay thử lại nào.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Viết thẳng vào `PaymentService` | Đọc một chỗ thấy hết | Ba việc lẫn nhau, chép lại cho kênh khác |
| Viết vào từng cổng thanh toán | Không cần class mới | Cổng nào cũng phải chép |
| **Lớp bọc cùng interface** | Bọc được mọi cổng, thêm bớt ở `Main` | Nhiều class nhỏ, phải nhìn `Main` mới biết có những lớp nào |

**Chọn cách này vì:** log và thử lại giống nhau cho mọi cổng, và không liên quan gì tới luật bán hàng.

Để lớp thử lại quyết định đúng, `charge` phải đổi từ trả `boolean` sang ba kết quả: `OK`, `DECLINED` (bị từ chối, thử
lại cũng vậy) và `DOWN` (lỗi tạm thời, nên thử lại).

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** muốn thêm việc kỹ thuật (log, thử lại, cache, đo thời gian) quanh nhiều class cùng interface.
- **Không nên dùng khi:** chỉ có một chỗ gọi và một việc thêm. Viết thẳng ra rõ hơn.
- **Bẫy:**
    - Đổi thứ tự bọc là đổi kết quả, compiler không nhắc. Phải có test.
    - Thử lại việc không an toàn khi làm hai lần.
    - Interface càng rộng thì lớp bọc càng nhiều hàm chỉ để chuyển tiếp.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| File code cũ phải sửa | 7 | 3 |
| Dòng đổi trong code cũ | +220 -52 | +47 -6 |
| Vòng lặp thử lại | 2 | 1 |

Bản trước làm luôn cả SMS và hoàn tiền, bản này lúc đó chưa có, nên số liệu chỉ để tham khảo.

**Còn mở:** bản thử của thư viện QuickPay không chặn trùng mã thanh toán, nên chưa chứng minh được khách không bị trừ
tiền hai lần khi thử lại.

## 7. Tự kiểm tra

**Câu 1.** Cổng trả về `DECLINED` vì không đủ tiền. Lớp thử lại nên làm gì?

<details>
<summary>Đáp án</summary>

Dừng ngay và trả về `DECLINED`. Thử lại cũng vậy thôi. Chỉ `DOWN` mới thử lại.

</details>

**Câu 2.** Thêm hàm `updateDescription` vào `ProductRepository`. Lớp cache phải làm gì?

<details>
<summary>Đáp án</summary>

Xóa sản phẩm đó khỏi cache rồi gọi vào bên trong. Nếu chỉ chuyển tiếp thì lần đọc sau vẫn ra mô tả cũ.

</details>

**Câu 3.** `new BufferedReader(new InputStreamReader(System.in))` trong Java có phải decorator không?

<details>
<summary>Đáp án</summary>

`BufferedReader` là decorator: nó bọc một `Reader` và cũng là một `Reader`, chỉ thêm bộ đệm. `InputStreamReader` thì là
adapter, vì nó đổi `InputStream` thành `Reader`.

</details>
