# CR5 — Thêm cổng thanh toán QuickPay

> **Nhánh:** `naive-cr` · **Nhật ký tổng:** [../nhat-ky-dau.md](../nhat-ky-dau.md) ·
> **Plan liên quan:** P3 (Adapter), S3 (Liskov Substitution), S5 (Dependency Inversion), F4 (Exception hay Result)

## Yêu cầu

Cửa hàng ký hợp đồng với cổng thanh toán thứ hai là **QuickPay**: phí rẻ hơn, nhưng SDK có cách
dùng khác hẳn cổng giả lập hiện tại (`PaymentService`, gọi là **FakePay**). Admin muốn chọn được
cổng đang dùng.

### SDK của QuickPay (code của bên thứ ba, không được sửa)

```java
package io.github.tuantha8203.external.quickpay;

public record QuickPayResult(String transactionId, int code) {
    // code: 0 = thành công, 51 = tài khoản không đủ tiền
}
```

```java
package io.github.tuantha8203.external.quickpay;

import java.util.function.Consumer;

public class QuickPayClient {

    private final String merchantId;
    private int sandboxCode = 0;
    private int sequence = 0;

    public QuickPayClient(String merchantId) {
        this.merchantId = merchantId;
    }

    // chỉ có ở môi trường sandbox: ép kết quả trả về cho mọi giao dịch
    public void setSandboxResult(int code) {
        this.sandboxCode = code;
    }

    // Trừ tiền. Kết quả KHÔNG trả về qua giá trị return, mà gọi lại qua onResult.
    // Ném IllegalArgumentException nếu orderRef rỗng hoặc amount <= 0.
    public void charge(String orderRef, long amount, Consumer<QuickPayResult> onResult) {
        if (orderRef == null || orderRef.isBlank()) {
            throw new IllegalArgumentException("orderRef is required");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        sequence++;
        onResult.accept(new QuickPayResult("QP-" + merchantId + "-" + sequence, sandboxCode));
    }
}
```

### Hai cổng khác nhau thế nào

|                | FakePay (`PaymentService`) | QuickPay (`QuickPayClient`)                       |
|----------------|----------------------------|---------------------------------------------------|
| Gọi thế nào    | `pay(amount)`              | `charge(orderRef, amount, onResult)`              |
| Báo kết quả    | Trả về `boolean`           | Gọi lại `onResult` với `code` (0 hoặc 51)         |
| Cần mã đơn     | Không                      | **Bắt buộc `orderRef`**                           |
| Số tiền 0      | Chấp nhận                  | **Ném `IllegalArgumentException`**                |
| Chế độ giả lập | `ok` / `fail` / `random`   | `setSandboxResult(0)` hoặc `setSandboxResult(51)` |

### Luật

1. Lệnh mới `payment gateway <fakepay|quickpay>` → `OK payment gateway <tên>`. Mặc định
   `fakepay`.
2. `payment set ok|fail|random` giữ nguyên, áp dụng cho **cổng đang chọn**. Với QuickPay:
   `ok` → code 0, `fail` → code 51, `random` → 50/50 giữa 0 và 51.
3. QuickPay trả code khác 0 → `ERROR PAYMENT_FAILED`, không thay đổi gì (giống FakePay thất bại).
4. Đơn có tổng tiền bằng 0 → **không gọi cổng nào**, coi như thanh toán thành công. Áp dụng cho
   cả hai cổng.
5. Không chạy `payment gateway` thì mọi thứ y như trước.

Test: nested class `Cr5QuickPay` trong `MainE2ETest` (6 test):

| Test                                        | Kiểm tra                                                     |
|---------------------------------------------|--------------------------------------------------------------|
| `switchGatewayCommand`                      | Lệnh `payment gateway quickpay`                              |
| `quickPayOk`                                | Checkout thành công qua QuickPay                             |
| `quickPayFailChangesNothing`                | QuickPay từ chối → `PAYMENT_FAILED`, giỏ, kho, đơn không đổi |
| `zeroTotalWithQuickPayDoesNotCallGateway`   | Đơn 0đ với QuickPay không bị lỗi `amount must be positive`   |
| `zeroTotalWithFakePayFailModeStillSucceeds` | Đơn 0đ với FakePay ở chế độ `fail` vẫn thành công            |
| `switchBackToFakePay`                       | Đổi qua QuickPay rồi đổi lại FakePay                         |

Hai test 0đ dùng `GIAM500K` (FIXED 500000 > subtotal 300000) ghép với `SHIP0` để tổng đúng bằng
0, và đặt chế độ thanh toán `fail`: nếu cổng bị gọi thì test đỏ.

## Phân tích

**Hai cổng làm cùng một việc nhưng nói hai kiểu khác nhau.** Cùng là "trừ tiền, cho biết được hay
không", nhưng:

- một cổng trả `boolean`, cổng kia gọi callback kèm mã số;
- một cổng không cần mã đơn, cổng kia bắt buộc;
- một cổng chịu được 0đ, cổng kia ném exception.

**Callback chạy đồng bộ.** `onResult` được gọi ngay bên trong `charge`, trước khi `charge` kết
thúc, nên không cần API nhận callback. Nhưng trong Java, biến cục bộ dùng trong lambda phải là *effectively final*, nên
không gán được kết quả ra ngoài theo cách thông thường:

```java
boolean ok = false;
client.

charge(ref, amount, result ->ok =(result.

code() ==0)); // lỗi compile
```

Phải dùng một "hộp chứa" (`int[]`, `AtomicInteger`...) để callback ghi kết quả vào.

**Đơn 0đ là chỗ hai cổng không thay thế được cho nhau.** Không có luật 4, QuickPay ném
`IllegalArgumentException("amount must be positive")`. Controller đang
`catch (RuntimeException e)`, nên khách sẽ thấy `ERROR amount must be positive`: thông báo nội bộ
của thư viện bên thứ ba lọt thẳng ra người dùng.

**`orderRef`:** QuickPay cần mã đơn **trước khi** trừ tiền, nhưng đơn chỉ được tạo (và mới có id)
**sau khi** thanh toán thành công.

## Giải pháp đề xuất

**Gói gọn mọi khác biệt vào trong `PaymentService`, giữ nguyên `boolean pay(long amount)`.**

`checkout` chỉ cần hỏi "trừ tiền được không?" và nhận `true` / `false`, như hiện nay. Mọi thứ mới (chọn cổng, dịch chế
độ giả lập, sinh mã tham chiếu, lấy kết quả từ callback, luật 0đ) nằm phía
sau hợp đồng đó.

```java
public boolean pay(long amount) {
    // luật đơn 0đ: không gọi cổng nào
    if (amount == 0) {
        return true;
    }
    if (gateway.equals("quickpay")) {
        // dịch mode sang mã sandbox của QuickPay
        int sandboxCode;
        if (mode.equals("ok")) {
            sandboxCode = 0;
        } else if (mode.equals("fail")) {
            sandboxCode = 51;
        } else {
            sandboxCode = Math.random() < 0.5 ? 0 : 51;
        }
        quickPayClient.setSandboxResult(sandboxCode);

        // tự sinh mã tham chiếu, checkout không cần biết
        String orderRef = "ORDER-" + System.currentTimeMillis();

        // callback chạy đồng bộ: dùng "hộp chứa" để lấy kết quả ra
        int[] resultCode = new int[1];
        quickPayClient.charge(orderRef, amount, result -> resultCode[0] = result.code());
        return resultCode[0] == 0;
    }
    // fakepay như cũ
    ...
}
```

Nguyên tắc: **giữ nguyên hợp đồng mà nơi gọi đang dùng**, đẩy mọi thứ mới vào phía sau hợp đồng
đó. Nhờ vậy `checkout` không phải sửa.

## Chỗ phải sửa

| File                                                              | Việc                                                                                                                   |
|-------------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------|
| `external/quickpay/QuickPayResult`, `QuickPayClient` (2 file mới) | Chép nguyên SDK                                                                                                        |
| `PaymentService`                                                  | Thêm field `gateway`, `quickPayClient`; constructor nhận `QuickPayClient`; `getGateway` / `setGateway`; `pay` như trên |
| `Main`                                                            | `new PaymentService(new QuickPayClient("shop"))`                                                                       |
| `ShopController`                                                  | Thêm nhánh `payment gateway`                                                                                           |
| `OrderService.checkout`                                           | **Không sửa**                                                                                                          |

## Kết quả trên bản thô

**Trước khi sửa code:** `Tests run: 67, Failures: 5`.

`quickPayFailChangesNothing` xanh sẵn: lệnh `payment gateway` chưa tồn tại nên bị bỏ qua (trả về
`ERROR UNKNOWN_COMMAND` mà test không kiểm tra), và FakePay ở chế độ `fail` cũng cho đúng kết quả
test chờ. **Test xanh vì sai lý do**: nhìn kết quả thôi thì không phân biệt được hai cổng.

**`git show --stat` của commit `e94bb7d` (`cr5: add QuickPay gateway behind PaymentService`):**

```
 src/main/java/io/github/tuantha8203/Main.java                             |  3 ++-
 src/main/java/io/github/tuantha8203/controller/ShopController.java        |  4 ++++
 src/main/java/io/github/tuantha8203/external/quickpay/QuickPayClient.java | 32 ++++++++++++++++++++++++++++++++
 src/main/java/io/github/tuantha8203/external/quickpay/QuickPayResult.java |  5 +++++
 src/main/java/io/github/tuantha8203/service/PaymentService.java           | 43 +++++++++++++++++++++++++++++++++++++++++++
 src/test/java/io/github/tuantha8203/MainE2ETest.java                      | 58 ++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
 6 files changed, 144 insertions(+), 1 deletion(-)
```

| Chỉ số                       | Giá trị                                                                                                                                                                                                                                                                             |
|------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Số file sửa / thêm           | 6 — 3 file code sửa (`PaymentService`, `Main`, `ShopController`), 2 file SDK mới, 1 file test                                                                                                                                                                                       |
| Số chỗ phải sửa              | 6 — `PaymentService` 3 (import; field, constructor, getter / setter; `pay`), `Main` 2 (import, dòng tạo `PaymentService`), `ShopController` 1 (nhánh `payment gateway`)                                                                                                             |
| Dòng code thêm / xoá         | Code của mình 49 / 1; SDK chép vào 37; test 58                                                                                                                                                                                                                                      |
| `OrderService.checkout`      | Không sửa                                                                                                                                                                                                                                                                           |
| Bug sinh ra khi sửa          | 0                                                                                                                                                                                                                                                                                   |
| Thay đổi hành vi có chủ đích | FakePay ở chế độ `fail` với đơn 0đ: trước báo `PAYMENT_FAILED`, giờ thành công (luật 4)                                                                                                                                                                                             |
| Rủi ro còn lại               | `payment gateway momo` được chấp nhận và lặng lẽ đi qua FakePay; `orderRef` không gắn với đơn; kết quả chỉ là `boolean`                                                                                                                                                             |
| Smell                        | Alternative Classes with Different Interfaces, Divergent Change (`PaymentService` đổi theo mỗi cổng), Switch Statements (`if` theo tên cổng), Primitive Obsession (`String` cho tên cổng, `boolean` cho kết quả), Hidden Dependency (`System.currentTimeMillis()`, `Math.random()`) |

Sau khi sửa: `Tests run: 67, Failures: 0, Errors: 0`.

**Ghi chú:**

- **Giữ nguyên hợp đồng `boolean pay(long)` giúp `checkout` không phải sửa.** Đây là CR đầu tiên mà
  phần nghiệp vụ chính không bị đụng tới. Cái giá dồn hết về `PaymentService`.
- **`PaymentService` giờ biết chi tiết của cả hai cổng**: tên cổng, cách dịch chế độ giả lập, cách
  lấy kết quả callback, mã thành công của QuickPay. Thêm cổng thứ ba là `pay` dài thêm một nhánh,
  thêm field, đổi constructor, sửa `Main`.
- **Không kiểm tra tên cổng.** `payment gateway momo` trả `OK`, rồi mọi giao dịch lặng lẽ đi qua
  FakePay vì `momo` không khớp `quickpay`. Lỗi kiểu "sai mà không ai biết", giống tham số thừa ở
  CR3.
- **Kết quả `boolean` mất thông tin:** không biết vì sao thất bại (thiếu tiền hay cổng lỗi), không
  có mã giao dịch để lưu vào đơn.
- **`orderRef` không gắn với đơn**, và `System.currentTimeMillis()` có thể trùng khi hai đơn đặt
  trong cùng một mili giây. Không đối soát được giao dịch QuickPay với đơn bên mình.
- **Luật đơn 0đ nằm trong class thanh toán:** luật nghiệp vụ lẫn trong code kỹ thuật, người đọc
  `checkout` không thấy.
- **Test e2e không phân biệt được hai cổng** khi chúng cho cùng kết quả (xem
  `quickPayFailChangesNothing`). Muốn biết chắc cổng nào được gọi thì phải test riêng phần thanh
  toán, mà điều đó lại khó vì `PaymentService` tự tạo mọi thứ bên trong (giống CR4).

## Hướng lâu dài (để dành cho giai đoạn 2)

- **F4 — Result thay cho `boolean`:** `sealed interface PaymentResult permits Paid, Declined`,
  mang mã giao dịch và lý do thất bại.
- **S5 — Dependency Inversion:** ứng dụng tự định nghĩa `interface PaymentGateway { PaymentResult
  charge(String paymentRef, long amount); }`; `checkout` chỉ phụ thuộc interface này.
- **P3 — Adapter:** mỗi cổng một class bọc (`FakePayGateway`, `QuickPayGateway`). Mọi chi tiết
  riêng của QuickPay (callback, hộp chứa, mã 0 / 51) nằm gọn trong `QuickPayGateway`. Thêm cổng
  thứ ba = thêm một class, không sửa code cũ.
- **S3 — Liskov Substitution:** mọi cổng tuân cùng một hợp đồng (ví dụ "amount luôn > 0, đơn 0đ
  được xử lý trước khi gọi cổng"), nên thay cổng này bằng cổng kia không làm đổi hành vi
  `checkout`. Luật 0đ chuyển về `checkout`, một chỗ duy nhất.
- **Lưu `paymentRef` và mã giao dịch cùng với đơn** để đối soát. Tạo đơn trạng thái "chờ thanh
  toán" trước khi trừ tiền thuộc phần vòng đời đơn hàng (CR7, P10 State).

## Sau refactor (điền ở giai đoạn 2)

| Chỉ số                             | Giá trị |
|------------------------------------|---------|
| Số file sửa / thêm                 |         |
| Số chỗ phải sửa                    |         |
| Có phải sửa code cũ không          |         |
| Thêm cổng thứ ba tốn bao nhiêu chỗ |         |

**Ghi chú:**