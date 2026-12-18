# S3. Liskov Substitution

> **Plan:** [17-S3-liskov-substitution](../plans/17-S3-liskov-substitution.md) · **Nhóm:** SOLID

**Nhớ một câu:** thay class này bằng class khác cùng interface thì người gọi không được ngạc nhiên.

## 1. Vấn đề

Một cổng thanh toán không hoàn tiền được, nhưng interface bắt phải có hàm `refund`, nên người viết ném lỗi:

```java
class CashOnDelivery implements Gateway {
    public void refund(String paymentRef) {
        throw new UnsupportedOperationException();
    }
}

void cancel(Gateway gateway) {
    log.add("đơn CANCELLED");
    gateway.refund("PAY-1");          // nổ ở đây
    log.add("trả hàng về kho");       // không bao giờ chạy tới
}
```

Compiler hài lòng. Lúc chạy thì đơn đã bị đánh dấu hủy mà hàng không về kho.

Trong dự án còn một ca khó thấy hơn. Thêm hai mã giảm giá trùng tên: bản PostgreSQL báo lỗi, còn bản giả dùng trong test
lặng lẽ ghi đè. Test xanh, chạy thật thì hỏng.

## 2. Khái niệm chính

### Liskov Substitution Principle (nguyên tắc thay thế)

- **Là gì:** chỗ nào dùng được kiểu cha thì phải dùng được mọi kiểu con, mà người gọi không cần biết và không gặp bất
  ngờ.
- **Ví dụ:** hai cây bút trong hộp bút. Cây nào cũng viết được. Một cây "bút" mà đặt xuống giấy là nổ thì không nên nằm
  trong hộp đó.
- **Dễ nhầm với:** "biên dịch được là thay được". Compiler chỉ kiểm tra tên hàm và kiểu dữ liệu, không kiểm tra cách cư
  xử.

### Hợp đồng (contract)

- **Là gì:** những điều interface hứa mà compiler không kiểm tra được, thường viết trong comment.
- **Gồm:** người gọi phải giữ gì ("số tiền lớn hơn 0") và class phải giữ gì ("bị từ chối thì trả về `DECLINED`, không
  ném lỗi").
- **Lưu ý:** phải có hợp đồng trước thì mới nói được ai vi phạm. QuickPay ném lỗi với 0đ không sai, vì hợp đồng ghi "lớn
  hơn 0".

### Ba cách vi phạm

| Vi phạm | Ví dụ |
| --- | --- |
| Đòi đầu vào chặt hơn lời hứa | Hợp đồng nhận mọi số tiền lớn hơn 0, class này đòi từ 10.000đ |
| Trả kết quả lỏng hơn lời hứa | Hứa không bao giờ `null`, class này trả `null` |
| Ném lỗi người gọi không ngờ tới | `UnsupportedOperationException` ở mục 1 |

### Contract test (test hợp đồng)

- **Là gì:** viết các lời hứa thành một bộ test chung, rồi chạy bộ đó cho **mọi** class cài interface, kể cả bản giả.

## 3. Áp dụng trong dự án

Bộ test chung là một class trừu tượng, `PaymentGatewayContract` (rút gọn):

```java
public abstract class PaymentGatewayContract {
    protected abstract PaymentGateway gateway(PaymentResult answer);    // lớp con cho biết tạo cổng nào

    @Test
    void reportsEveryResult() {
        for (PaymentResult result : PaymentResult.values()) {
            assertEquals(result, gateway(result).charge("PAY-1", new Money(330000)));
        }
    }
}

class QuickPayAdapterTest extends PaymentGatewayContract { ... }        // chạy lại toàn bộ test trên
class FakePayGatewayTest extends PaymentGatewayContract { ... }
```

`CouponRepositoryContract` làm tương tự. Nó đỏ ngay ở bản giả với ca trùng mã, và nhờ vậy bản giả được sửa để báo lỗi
như bản thật.

Còn chuyện hoàn tiền thì chữa bằng cách không hứa điều không làm được. Hoàn tiền là interface riêng `Refundable`, và
`QuickPayAdapter` không cài nó. Đưa một cổng không hoàn tiền được vào chỗ cần `Refundable` là không biên dịch được.
Khách gặp trường hợp này thì nhận `REFUND_NOT_SUPPORTED`, và đơn chưa bị đổi gì.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Chỉ ghi hợp đồng trong comment | Không tốn công | Không ai kiểm tra |
| Người gọi dùng `instanceof` để tránh class "khó" | Sửa nhanh một chỗ | Mọi nơi gọi đều phải nhớ |
| **Contract test, và tách interface khi có class không làm được** | Class mới sai là test đỏ | Phải viết bộ test chung |

**Chọn cách này vì:** đã có ba cổng và hai bản kho mã, và test nào cũng dựa vào bản giả.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** interface có từ hai bản cài đặt, tính cả bản giả trong test.
- **Không nên dùng khi:** chỉ có một bản và không có bản giả. Test thường là đủ.
- **Bẫy:**
    - Hứa cả thứ người gọi không cần, làm class mới bị trói vô ích.
    - Làm bộ test chung xanh bằng `if` theo từng class. Lúc đó hợp đồng đã vỡ rồi.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Cổng thanh toán được kiểm tra theo hợp đồng | 0 trên 3 | 3 trên 3 |
| Bản kho mã giảm giá được kiểm tra | 0 trên 2 | 2 trên 2 |
| Thêm trùng mã ở bản giả | Lặng lẽ ghi đè | Báo lỗi như bản thật |

Sửa bản giả xong thì lộ ra một test cũ thêm cùng một mã hai lần, việc mà database thật không cho phép.

**Còn mở:** bản giả của giỏ hàng, sản phẩm và đơn hàng chưa có contract test.

## 7. Tự kiểm tra

**Câu 1.** `Square extends Rectangle`, và `setWidth` của hình vuông đổi luôn chiều cao. Có vi phạm không?

<details>
<summary>Đáp án</summary>

Có, nếu `Rectangle` hứa rằng đổi chiều rộng thì chiều cao giữ nguyên. Người gọi đặt rộng 5, cao 4 rồi tính diện tích sẽ
không ra 20.

</details>

**Câu 2.** `List.of(1, 2).add(3)` ném `UnsupportedOperationException`. Có giống mục 1 không?

<details>
<summary>Đáp án</summary>

Giống về dấu hiệu. Tài liệu của `List` có ghi `add` là hàm tùy chọn nên không sai hợp đồng, nhưng người gọi vẫn dễ bị
bất ngờ.

</details>

**Câu 3.** Vì sao bản giả trong test cũng phải giữ hợp đồng?

<details>
<summary>Đáp án</summary>

Vì unit test chạy trên nó. Nó cư xử khác bản thật thì test xanh không nói lên điều gì về lúc chạy thật.

</details>
