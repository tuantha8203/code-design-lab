# F4. Exception hay Result

> **Plan:** [08-F4-exception-hay-result](../plans/08-F4-exception-hay-result.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** lỗi khách cần biết và lỗi hệ thống là hai loại khác nhau, đừng để chung một kiểu.

## 1. Vấn đề

Database bị ngắt, và khách hàng đọc được thông báo `ERROR org.postgresql...`. Lẽ ra đó là thứ chỉ người vận hành mới
thấy.

```java
// service: lỗi nghiệp vụ là chuỗi gõ tay
throw new RuntimeException("COUPON_EXPIRED");

// controller: bắt mọi thứ, in thẳng ra cho khách
} catch (RuntimeException e) {
    return "ERROR " + e.getMessage();
}
```

Có ba chỗ hỏng:

- "Mã hết hạn" và "database chết" cùng là `RuntimeException`, nên controller không phân biệt được.
- Gõ nhầm `"COUPON_EXPIRD"` vẫn biên dịch bình thường.
- `findBySku` trả `null` khi không tìm thấy. Quên kiểm tra là `NullPointerException`.

## 2. Khái niệm chính

### Lỗi nghiệp vụ

- **Là gì:** chuyện lường trước được và xảy ra hằng ngày. Khách cần biết lý do.
- **Ví dụ:** mã hết hạn, hết hàng.

### Lỗi hạ tầng

- **Là gì:** công cụ bên dưới bị hỏng. Khách chỉ cần biết "hệ thống lỗi", chi tiết ghi vào log.
- **Ví dụ:** mất kết nối database.

### Lỗi lập trình

- **Là gì:** bug trong code, đáng lẽ không bao giờ xảy ra.
- **Ví dụ:** truyền số âm vào `Money` ở giữa một phép tính.

### Exception (ngoại lệ)

- **Là gì:** lỗi được ném ra, tự bay qua các hàm ở giữa cho tới khi có người bắt.
- **Điểm yếu:** nhìn chữ ký hàm không biết nó có thể ném gì, và compiler không nhắc phải bắt (với loại
  `RuntimeException`).

### Result (kết quả hoặc lỗi)

- **Là gì:** hàm trả về một giá trị là **một trong hai**: thành công kèm kết quả, hoặc thất bại kèm lỗi.
- **Ví dụ:**

```java
sealed interface Result<T, E> {
    record Ok<T, E>(T value) implements Result<T, E> { }
    record Err<T, E>(E error) implements Result<T, E> { }
}
```

- **Điểm mạnh:** muốn lấy kết quả thì phải mở ra, nên không quên xử lý lỗi được.
- **Điểm yếu:** mỗi hàm ở giữa phải tự mở ra và chuyển tiếp. Và nếu không cần kết quả mà bỏ qua giá trị trả về thì lỗi
  biến mất trong im lặng.

### Optional (có thể không có)

- **Là gì:** kiểu có sẵn trong Java, nói rõ rằng kết quả có thể không tồn tại.
- **Khác `null` ở đâu:** muốn lấy giá trị thì phải trả lời "không có thì sao?", ví dụ `orElseThrow(...)`.

## 3. Áp dụng trong dự án

Mỗi loại lỗi một kiểu:

```java
public enum ErrorCode { PRODUCT_NOT_FOUND, OUT_OF_STOCK, COUPON_EXPIRED, ... }   // gõ sai là không biên dịch

throw new ShopException(ErrorCode.COUPON_EXPIRED);       // nghiệp vụ
throw new RepositoryException(sqlException);             // hạ tầng
```

Chỉ một nơi đổi lỗi thành chữ, `ShopController.handle` (rút gọn):

```java
try {
    return group.run(parts);
} catch (ShopException e) {
    return "ERROR " + e.code();
} catch (RuntimeException e) {
    LOG.log(ERROR, "Lỗi ngoài dự kiến khi chạy lệnh: " + command, e);
    return "ERROR INTERNAL_ERROR";
}
```

Quay lại tình huống ở mục 1: database ngắt thì khách thấy `ERROR INTERNAL_ERROR`, còn chi tiết nằm trong log. Các hàm
`find...` trả về `Optional` thay cho `null`.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Giữ `RuntimeException` với chuỗi | Không phải làm gì | Lỗi database lộ ra cho khách |
| FP: `Result` | Quên xử lý lỗi là không biên dịch, nhìn chữ ký biết có thể lỗi | Mọi hàm ở giữa phải chuyển tiếp |
| **OOP: `ShopException` mang `ErrorCode`** | Hàm ở giữa không phải viết gì | Nhìn chữ ký không biết có thể lỗi gì |

**Chọn cách này vì:** mọi lỗi nghiệp vụ được xử lý y như nhau, ở đúng một chỗ: in mã lỗi ra. Bắt các hàm ở giữa chuyển
tiếp thì không được gì. Cũng vì vậy một class là đủ, không cần mỗi lỗi một class. Chi tiết ở
[ADR 03](../adr/03-F4-loi-nghiep-vu-dung-exception.md).

## 5. Khi nào dùng, khi nào không

- **Dùng exception khi:** lỗi chỉ được xử lý ở một nơi, xa chỗ xảy ra.
- **Dùng `Result` khi:** người gọi ngay bên trên phải phản ứng khác nhau theo từng lỗi, ví dụ hết hàng thì gợi ý món
  khác.
- **Bẫy:**
    - Dùng `Result` cho cả lỗi database: hàm nào cũng chuyển tiếp một lỗi mà không ai xử lý được.
    - Bắt rộng rồi nuốt mất lỗi. Bắt rộng **ở rìa ngoài cùng và có ghi log** thì tốt; bắt rộng rải rác thì che bug.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Khách thấy gì khi database lỗi | `ERROR org.postgresql...` | `ERROR INTERNAL_ERROR` |
| Gõ sai mã lỗi | Vẫn biên dịch | Không biên dịch |
| Hàm trả `null` khi không tìm thấy | 3 | 0 |
| Chỗ bắt lỗi trong controller | 5 | 1 |

**Còn mở:** gõ thiếu tham số (`order show abc`) cũng ra `INTERNAL_ERROR`, dù là lỗi của người gõ.

## 7. Tự kiểm tra

**Câu 1.** Khách nhập sai mật khẩu. Đây là loại lỗi nào?

<details>
<summary>Đáp án</summary>

Lỗi nghiệp vụ. Lường trước được, xảy ra thường xuyên, và khách cần biết.

</details>

**Câu 2.** `saveOrder(order);` trả về `Result` nhưng dòng này không nhận lại. Chuyện gì xảy ra khi lưu thất bại?

<details>
<summary>Đáp án</summary>

Không có gì báo. Chương trình chạy tiếp như đã lưu xong. Exception thì vẫn nổ ra trong trường hợp này.

</details>

**Câu 3.** Vì sao không tạo `CouponExpiredException`, `OutOfStockException`... cho từng lỗi?

<details>
<summary>Đáp án</summary>

Vì mọi lỗi đều được xử lý giống nhau. Nhiều class chỉ đáng khi có nơi bắt riêng từng loại để làm việc khác nhau.

</details>
