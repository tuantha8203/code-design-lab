# P6. Facade

> **Plan:** [23-P6-facade](../plans/23-P6-facade.md) · **Nhóm:** Design pattern

**Nhớ một câu:** một cửa vào đơn giản, che một nhóm thứ phức tạp phía sau.

## 1. Vấn đề

Cửa hàng có giao diện dòng lệnh, giờ cần thêm REST API. Một lần đặt hàng phải làm nhiều bước đúng thứ tự: kiểm tra, tính
giá, trừ tiền, lưu đơn, trừ kho, xóa giỏ, báo tin.

Giả sử API tự viết lại các bước đó:

```java
// trong API
checkoutRules.check(...);
PricedCart cart = pricingService.price(...);
paymentService.pay(cart.price().total());
orderRepository.insert(order);
// quên trừ kho
```

Có hai bản của cùng một quy trình. Sửa bản này quên bản kia là khách mua qua web và khách mua qua dòng lệnh theo hai
luật khác nhau.

## 2. Khái niệm chính

### Facade (mặt tiền)

- **Là gì:** một class cho ra một hàm đơn giản, và che các thành phần phải phối hợp với nhau ở phía sau.
- **Ví dụ:** lễ tân khách sạn. Bạn nói "tôi cần dọn phòng", không phải tự gọi tổ buồng, giặt ủi và kho.

### Facade khác Adapter

- [Adapter](16-P3-adapter.md) **đổi hình dạng** một thứ cho khớp một interface có sẵn, thường chỉ bọc một thứ.
- Facade **làm cho dễ dùng**. Không phải khớp với interface nào, nó tự đặt ra một hàm cho cả nhóm.

### God class (class ôm hết)

- **Là gì:** class biết và làm quá nhiều thứ. Facade rất dễ thành God class nếu cứ nhét thêm luật vào.
- **Cách tránh:** Facade chỉ **điều phối**, gọi đúng thứ tự. Luật và phép tính nằm ở các thành phần phía sau.

### Phần keo của giao diện

- **Là gì:** việc riêng của từng giao diện: đọc tham số, đổi lỗi, in kết quả. Facade không lo phần này.

## 3. Áp dụng trong dự án

Facade đã có sẵn từ đầu, chỉ là chưa ai gọi tên: `OrderService.checkout`. Cả hai giao diện cùng gọi nó:

```java
// Dòng lệnh, controller/OrderCommands.java
Order order = orderService.checkout(customer, couponCodes);
return "OK order " + order.id() + " total=" + order.price().total().amount();

// REST, controller/ApiController.java: cũng gọi orderService.checkout(...), rồi đổi kết quả thành JSON
```

Việc thật sự làm trong bài này là dọn phần keo và viết API:

- Đổi số lượng và mã giảm giá từ dữ liệu thô nằm ở `ShopInput`, hai giao diện dùng chung.
- API đổi `ErrorCode` thành mã HTTP bằng một `switch` không có `default`, nên thêm mã lỗi mà quên chọn mã HTTP là không
  biên dịch được.

Quay lại tình huống ở mục 1: API không viết lại bước nào, nên không thể quên trừ kho.

**Facade không lo chuyện chạy cùng lúc.** Giờ có hai giao diện, hai lệnh có thể chạy song song, nên mỗi lúc chỉ cho một
lệnh chạy bằng một khóa chung. Thử bỏ khóa đi thì 8 khách cùng mua được một món hàng cuối cùng.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| API tự viết các bước | Không phụ thuộc `OrderService` | Hai bản quy trình, sẽ lệch nhau |
| Thêm class `CheckoutService` bọc `OrderService` | Có class tên là facade | Chỉ chuyển tiếp, không che thêm gì |
| Một `ShopFacade` cho mọi chức năng | Một cửa duy nhất | Thành God class |
| **Dùng luôn `OrderService.checkout`** | Không thêm gì | Không |

**Chọn cách này vì:** nó đã làm đúng việc của một Facade. Nhận ra và gọi đúng tên là đủ.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** có từ hai nơi phải làm cùng một chuỗi bước trên nhiều thành phần.
- **Không nên dùng khi:** phía sau chỉ có một thành phần. Facade lúc đó chỉ là một lớp chuyển tiếp.
- **Bẫy:** thêm dần luật nghiệp vụ vào Facade.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm API | 5 | 5 (2 file test) |
| File code cũ phải sửa | 2 | 1 |
| Dòng đổi trong `OrderService` | 0 | 0 |

Số liệu gần như không đổi, vì bản code đầu tiên cũng đã có Facade này.

**Còn mở:** khóa chung chỉ đúng khi chạy một tiến trình. Hai tiến trình cùng một database vẫn bán trùng được. Cách đúng
là dùng transaction và trừ kho có điều kiện ở database.

## 7. Tự kiểm tra

**Câu 1.** Class `MediaPlayer.play(file)` tự mở file, chọn bộ giải mã, đồng bộ âm thanh và hình. Đây là pattern gì?

<details>
<summary>Đáp án</summary>

Facade. Một hàm đơn giản che nhiều thành phần phải phối hợp.

</details>

**Câu 2.** `OrderFacade.ship(id)` chỉ có một dòng `orderService.shipOrder(id)`. Có đáng không?

<details>
<summary>Đáp án</summary>

Không. Nó không che gì thêm, chỉ là một bước nhảy khi đọc code.

</details>

**Câu 3.** Facade có làm code phía sau bớt phức tạp không?

<details>
<summary>Đáp án</summary>

Không. Độ phức tạp vẫn còn đó. Facade chỉ giúp người gọi không phải biết tới nó.

</details>
