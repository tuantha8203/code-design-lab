# F5. Hàm hay object

> **Plan:** [19-F5-ham-hay-object](../plans/19-F5-ham-hay-object.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** một việc, không trạng thái, không cần tên thì một hàm là đủ; còn lại thì dùng class.

## 1. Vấn đề

Luật "giỏ không được rỗng" chỉ có một câu `if`, nhưng tốn cả một file:

```java
public class CartNotEmptyRule implements CheckoutRule<CheckoutRequest> {
    @Override
    public void check(CheckoutRequest request) {
        if (request.items().isEmpty()) {
            throw new ShopException(ErrorCode.CART_EMPTY);
        }
    }
}
```

Ở chỗ khác thì ngược lại. Vòng lặp thử lại nằm trong một class gắn với cổng thanh toán. Sau này gửi SMS cũng cần thử
lại, mà SMS trả về kiểu khác, nên sẽ phải chép vòng lặp.

Cả hai đều dẫn tới một câu hỏi: khi nào nên viết class, khi nào một hàm là đủ?

## 2. Khái niệm chính

### Hàm là một giá trị

- **Là gì:** hàm cất được vào biến, truyền vào hàm khác, hoặc trả về, giống như một con số.
- **Ví dụ:** `Predicate<String> isEmpty = s -> s.isEmpty();`

### Lambda

- **Là gì:** cách viết ngắn của một hàm không tên: `x -> x + 1`.
- **Trong Java:** interface có **đúng một hàm** thì nhận được lambda. Nên `CheckoutRule` nhận cả class lẫn lambda mà
  không phải sửa gì.

### Higher-order function (hàm bậc cao)

- **Là gì:** hàm nhận một hàm khác, hoặc trả về một hàm.
- **Ví dụ:** hàm thử lại ở mục 3 nhận vào "việc cần làm" và "thế nào là thất bại". Nó không biết mình đang thử lại việc
  gì.

### Closure (hàm nhớ dữ liệu xung quanh)

- **Là gì:** lambda dùng được biến ở nơi nó sinh ra, kể cả khi được gọi sau đó.
- **Hệ quả:** cần nhớ một bảng cấu hình thì chưa phải lý do để tạo class, vì hàm cũng nhớ được.

### Pattern và hàm

- Nhiều pattern sinh ra khi ngôn ngữ chưa truyền được hàm. Strategy, Decorator hay một mắt xích trong chuỗi kiểm tra đều
  viết được bằng một hàm, nếu interface chỉ có một hàm.

## 3. Áp dụng trong dự án

Lúc làm bài này, code thật không đổi. Bài so sánh nằm trong `FunctionOrObjectTest`, trên ba chỗ có hình dạng khác nhau:

| Chỗ | Đặc điểm | Nên dùng |
| --- | --- | --- |
| Cách giao hàng | 3 hàm phải đi cùng nhau | Class |
| Thử lại | Một vòng lặp, dùng cho nhiều kiểu kết quả | Hàm |
| Luật đặt hàng | Một hàm, nhưng hầu hết cần kho dữ liệu hoặc con số giới hạn | Class, cho cùng một kiểu |

Sau đó hoàn tiền và SMS cùng cần thử lại, nên vòng lặp được tách thành hàm ở `infra/Retry.java`:

```java
static <R> R whileFailing(Predicate<R> failed, Supplier<R> call) {
    R result = call.get();
    for (int attempt = 2; attempt <= MAX_ATTEMPTS && failed.test(result); attempt++) {
        result = call.get();
    }
    return result;
}

Retry.whileFailing(result -> result == PaymentResult.DOWN, () -> inner.charge(paymentRef, amount));   // thanh toán
Retry.whileFailing(sent -> !sent, () -> inner.send(event));                                          // SMS
```

Quay lại tình huống ở mục 1: vòng lặp chỉ có một bản. Lớp bọc vẫn còn để giữ interface, hàm bên trong giữ vòng lặp. Dùng
chung cả hai cũng được.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| **OOP: class** | Có tên để tìm, nhiều hàm đi cùng nhau thì compiler canh | Luật một dòng vẫn tốn một file |
| FP: hàm | Ngắn, dùng lại cho nhiều kiểu | Không có tên lúc in ra; tách thành nhiều `Map` thì quên một cái là lỗi lúc chạy |

**Chọn class ở cả ba chỗ lúc đó vì:** cách giao có ba hàm đi cùng nhau, luật đặt hàng cần giữ cùng một kiểu, còn thử lại
mới có một chỗ dùng. Khi có chỗ thứ hai thì tách hàm. Chi tiết ở
[ADR 05](../adr/05-F5-giu-class-tach-ham-khi-co-cho-dung-thu-hai.md).

## 5. Khi nào dùng, khi nào không

Hỏi ba câu. Có một câu trả lời "có" thì dùng class, cả ba "không" thì dùng hàm:

1. Có từ hai hàm phải đi cùng nhau không?
2. Có trạng thái thay đổi giữa các lần gọi không? Ví dụ đếm số lần thử.
3. Có cần tên để tìm, so sánh, hoặc hiện ra khi lỗi không?

- **Bẫy:**
    - Lambda dài hơn vài dòng. Đó là một class không có tên.
    - Tách hàm dùng chung khi mới có một chỗ dùng. Lúc đó chỉ đang đoán chỗ thứ hai cần gì.

## 6. Kết quả

| Chỉ số | Class | Hàm |
| --- | --- | --- |
| Quên luật miễn ship khi thêm cách giao | Không biên dịch được | Lỗi lúc chạy |
| Số vòng lặp khi thử lại cho 2 kênh | 2 | 1 |
| Số dòng của luật "giỏ không rỗng" | 14 | 5 |

**Còn mở:** không.

## 7. Tự kiểm tra

**Câu 1.** Cần một object đếm xem nó đã được gọi bao nhiêu lần. Class hay hàm?

<details>
<summary>Đáp án</summary>

Class. Có trạng thái thay đổi giữa các lần gọi.

</details>

**Câu 2.** Sắp xếp danh sách đơn theo tổng tiền. Có nên viết `class OrderTotalComparator` không?

<details>
<summary>Đáp án</summary>

Thường là không. Một hàm là đủ: `comparing(order -> order.price().total().amount())`. Nếu dùng ở nhiều nơi thì đặt nó
vào một hằng số có tên.

</details>

**Câu 3.** `interface Shape { area(); perimeter(); }` có nhận lambda được không?

<details>
<summary>Đáp án</summary>

Không. Nó có hai hàm, mà lambda chỉ thay được interface có đúng một hàm.

</details>
