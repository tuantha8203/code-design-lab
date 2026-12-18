# F7. Mô hình hóa trạng thái bằng kiểu

> **Plan:** [21-F7-mo-hinh-hoa-trang-thai-bang-kieu](../plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** tốt nhất là viết code sao cho điều sai không viết ra được.

## 1. Vấn đề

Sau [bài State](20-P10-state.md), giao một đơn đã hủy thì bị chặn. Nhưng dòng code sai vẫn viết được, và chỉ lộ ra lúc
chạy:

```java
new CancelledState().ship();       // biên dịch bình thường, chạy mới ném INVALID_STATUS
```

Thêm một vấn đề nữa: quên luật của một trạng thái mới cũng biên dịch được. Vì mặc định là từ chối, đơn rơi vào trạng
thái đó sẽ kẹt luôn.

Và bốn trạng thái với ba bước chuyển đang tốn 6 file, 97 dòng.

## 2. Khái niệm chính

### Make illegal states unrepresentable (điều sai không viết ra được)

- **Là gì:** thiết kế kiểu dữ liệu để compiler từ chối trạng thái sai, thay vì viết `if` kiểm tra lúc chạy.
- **Ví dụ:** phích cắm ba chấu không cắm ngược được. Không cần biển báo "đừng cắm ngược".

### Mỗi trạng thái một kiểu

- **Là gì:** không có một class `Order` chung với field trạng thái. Mỗi trạng thái là một kiểu, và hàm chỉ nhận đúng
  kiểu nó cần:

```java
sealed interface Order permits PaidOrder, ShippingOrder, CompletedOrder, CancelledOrder { }

static ShippingOrder ship(PaidOrder order) { ... }

ship(cancelledOrder);              // không biên dịch được
```

- **Lợi ích thêm:** mỗi kiểu mang dữ liệu riêng. Chỉ `CancelledOrder` mới có ngày hủy.
- **Giới hạn:** đơn đọc từ database lên thì compiler không biết nó đang ở trạng thái nào. Vẫn phải kiểm tra lúc chạy một
  lần ở cửa vào.

### Enum (danh sách giá trị cố định)

- **Là gì:** kiểu chỉ có vài giá trị định sẵn. Gõ sai tên là không biên dịch được, khác với chuỗi.

### Exhaustive switch (`switch` phủ hết mọi ca)

- **Là gì:** `switch` dạng trả về giá trị, trên `enum` hoặc sealed type, mà không có `default`. Compiler bắt phải đủ mọi
  ca.
- **Lợi ích:** thêm một trạng thái là compiler chỉ ra chỗ còn thiếu. Viết `default` vào thì mất lợi ích này.

## 3. Áp dụng trong dự án

Cả luật nằm trong một file, `model/OrderStatus.java`:

```java
public enum OrderStatus {
    PAID, SHIPPING, COMPLETED, CANCELLED;

    private Set<OrderStatus> next() {
        return switch (this) {                              // không có default
            case PAID -> Set.of(SHIPPING, CANCELLED);
            case SHIPPING -> Set.of(COMPLETED);
            case COMPLETED, CANCELLED -> Set.of();
        };
    }

    public OrderStatus moveTo(OrderStatus target) {
        if (!next().contains(target)) {
            throw new ShopException(ErrorCode.INVALID_STATUS);
        }
        return target;
    }
}
```

Quay lại mục 1, phần nào được giải quyết:

- **Quên luật của trạng thái mới:** không biên dịch được nữa.
- **6 file:** còn 1 file, đọc một lượt là thấy cả bảng.
- **Giao đơn đã hủy:** vẫn chỉ bị chặn lúc chạy. Bù lại, test thử đủ cả 16 cặp trạng thái.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| OOP: mỗi trạng thái một class (State) | Chứa được cách xử lý dài, khác nhau | 6 file; quên luật thì đơn bị kẹt, không ai báo |
| **Ở giữa: `enum` và bảng chuyển** | 1 file, quên luật là không biên dịch | Bước sai chỉ bị chặn lúc chạy |
| FP: mỗi trạng thái một kiểu | Bước sai không biên dịch được | Phải đổi qua lại với database bằng tay, thêm trạng thái phải sửa 6 chỗ |

**Chọn cách này vì:** các trạng thái không có dữ liệu riêng hay cách xử lý riêng. Và lệnh nào cũng bắt đầu bằng việc đọc
đơn từ database, nên cách FP vẫn phải kiểm tra lúc chạy; phần được compiler bảo vệ sau đó chỉ còn một, hai dòng. Chi
tiết ở [ADR 06](../adr/06-F7-enum-cho-trang-thai-don-hang.md).

## 5. Khi nào dùng, khi nào không

- **Dùng `enum` khi:** trạng thái chỉ khác nhau ở bước được đi.
- **Dùng mỗi trạng thái một kiểu khi:** mỗi trạng thái có dữ liệu riêng (mã vận đơn, lý do hủy) và object sống lâu trong
  bộ nhớ.
- **Dùng State khi:** mỗi trạng thái xử lý cùng một hành động theo cách dài và khác nhau.
- **Bẫy:** tưởng có kiểu chặt rồi thì không cần kiểm tra lúc chạy nữa. Dữ liệu từ database và từ người dùng luôn phải
  kiểm tra ở cửa vào.

## 6. Kết quả

| Chỉ số | Trước (State) | Sau (`enum`) |
| --- | --- | --- |
| Số file cho trạng thái đơn | 6 | 1 |
| Số dòng | 97 | 26 |
| Quên luật của trạng thái mới | Biên dịch được | Không biên dịch được |

Dùng một pattern rồi bỏ đi cũng là một kết quả. State không sai, chỉ lớn hơn bài toán.

**Còn mở:** có nên thêm trạng thái "đang hoàn tiền" không? Nó để lại dấu vết nếu chương trình chết giữa lúc hoàn tiền,
nhưng cần thêm lệnh để xử lý các đơn bị kẹt.

## 7. Tự kiểm tra

**Câu 1.** `class User { String email; boolean emailVerified; }`. Làm sao để hàm gửi hóa đơn không thể nhận email chưa
xác minh?

<details>
<summary>Đáp án</summary>

Tạo kiểu `VerifiedEmail`, chỉ tạo được sau khi xác minh, và cho hàm gửi hóa đơn nhận đúng kiểu đó.

</details>

**Câu 2.** Thêm `REFUNDING` vào `OrderStatus` mà quên sửa `next()`. Chuyện gì xảy ra?

<details>
<summary>Đáp án</summary>

Không biên dịch được, vì `switch` thiếu một ca. Nếu có `default -> Set.of()` thì sẽ biên dịch được và đơn bị kẹt ở đó.

</details>

**Câu 3.** Vì sao cách "mỗi trạng thái một kiểu" chặt nhất mà lại không được chọn?

<details>
<summary>Đáp án</summary>

Vì mọi lệnh đều đọc đơn từ database lên, và ở đó vẫn phải kiểm tra lúc chạy. Phần được lợi quá ít so với số chỗ phải
viết thêm.

</details>
