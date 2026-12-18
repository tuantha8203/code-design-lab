# F1. Bất biến và value object

> **Plan:** [02-F1-bat-bien-va-value-object](../plans/02-F1-bat-bien-va-value-object.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** kiểm tra dữ liệu ngay lúc tạo, rồi không cho sửa nữa, thì dữ liệu sai không thể tồn tại.

## 1. Vấn đề

Ở bản code đầu tiên, gõ lệnh thêm **âm 5** cái áo vào giỏ thì chương trình trả về `OK`.

```java
public void addToCart(String customer, String sku, int quantity) {
    // ...
    if (alreadyInCart + quantity > product.getStock()) {   // 0 + (-5) > 10 là sai, nên lọt qua
        throw new RuntimeException("OUT_OF_STOCK");
    }
    cartRepository.addQuantity(customer, sku, quantity);   // lưu -5 vào giỏ
}
```

`int` chứa được mọi số nguyên, kể cả số âm. Muốn chặn thì mỗi hàm nhận số lượng phải tự nhớ viết `if`, quên một chỗ là
lọt.

`Order` cũng hở, theo kiểu khác: field nào cũng có setter public.

```java
order.setTotal(0);   // đứng ở đâu trong code cũng viết được dòng này
```

Khi một đơn có tổng tiền sai, phải tìm khắp code mới biết ai đã sửa nó.

## 2. Khái niệm chính

### Value object (đối tượng giá trị)

- **Là gì:** một kiểu nhỏ đại diện cho một giá trị. Nó tự kiểm tra lúc được tạo. Hai object có cùng giá trị thì được coi
  là bằng nhau.
- **Ví dụ:** `new Money(5000)` bằng `new Money(5000)`, giống như hai tờ 5.000đ có giá trị như nhau, không ai hỏi là tờ
  nào.
- **Dễ nhầm với:** entity, ở ngay dưới.

### Entity (thực thể)

- **Là gì:** thứ có danh tính riêng, thường là một `id`. Các thông tin khác đổi thì nó vẫn là chính nó.
- **Ví dụ:** đơn hàng #1 chuyển từ `PAID` sang `SHIPPING` vẫn là đơn #1. Hai đơn giống hệt nhau về hàng và tiền vẫn là
  hai đơn khác nhau.
- **Cách phân biệt:** giá trị đổi thì nó còn là cùng một thứ không? Còn thì là entity, không còn thì là value object.

### Immutability (bất biến)

- **Là gì:** object tạo xong thì không sửa được. Muốn giá trị khác thì tạo object mới.
- **Ví dụ:** `a.plus(b)` không làm `a` thay đổi, nó trả về một `Money` mới.
- **Dễ nhầm với:** `final`. `final` chỉ cấm biến trỏ sang object khác, còn object đang được trỏ tới vẫn sửa được:

```java
final List<String> items = new ArrayList<>();
items.add("áo");             // được
items = new ArrayList<>();   // không biên dịch
```

### Encapsulation (đóng gói)

- **Là gì:** giấu dữ liệu bên trong object. Bên ngoài chỉ thay đổi được nó qua các method có kiểm tra.
- **Ví dụ:** tài khoản ngân hàng không cho gán thẳng số dư, chỉ cho gọi `withdraw(amount)`, và hàm này từ chối nếu không
  đủ tiền.
- **Dễ nhầm với:** "field `private` kèm getter và setter". Setter không kiểm tra gì thì cũng hở như field public.

Encapsulation và immutability cùng bảo vệ một thứ: object luôn ở trạng thái hợp lệ. Encapsulation cho sửa nhưng có kiểm
soát, immutability thì không cho sửa.

### Aliasing (nhiều biến cùng trỏ tới một object)

- **Là gì:** biến trong Java không chứa object, chỉ chứa địa chỉ của nó. Hai biến giữ cùng địa chỉ thì sửa qua biến này,
  biến kia cũng thấy.
- **Ví dụ:** hai đơn được tạo từ cùng một list:

```java
List<OrderLine> shared = new ArrayList<>(List.of(shirt));
LeakyOrder first = new LeakyOrder(shared);    // LeakyOrder giữ luôn list nhận được, không chép
LeakyOrder second = new LeakyOrder(shared);

first.addLine(jeans);                         // đơn thứ hai cũng có thêm quần
```

- **Cách chữa:** chép list lúc nhận vào. `List.copyOf` vừa chép vừa khóa không cho sửa.

### Tell, Don't Ask (bảo object làm, đừng lấy dữ liệu ra tự làm)

- **Là gì:** việc gì cần dữ liệu của object nào thì để object đó làm.
- **Ví dụ:** chặn tiền giảm không vượt quá tiền hàng:

```java
if (discount > subtotal) {          // hỏi rồi tự làm
    discount = subtotal;
}

discount.min(subtotal)              // bảo Money làm
```

## 3. Áp dụng trong dự án

Số lượng có kiểu riêng, nằm ở `model/Quantity.java`:

```java
public record Quantity(int value) {
    public Quantity {                // chạy mỗi lần tạo, không có đường nào khác để tạo
        if (value <= 0) {
            throw new IllegalArgumentException("Số lượng phải lớn hơn 0: " + value);
        }
    }
}
```

Quay lại tình huống ở mục 1: `new Quantity(-5)` ném lỗi ngay, nên số âm không tới được giỏ hàng, và lệnh trả về
`ERROR INVALID_QUANTITY`. Hàm nào nhận `Quantity` cũng không cần kiểm tra lại. `Money` và `CouponCode` làm theo cùng
cách.

`Order` không còn setter, nằm ở `model/Order.java` (rút gọn):

```java
public record Order(long id, String customer, List<OrderLine> lines) {
    public Order {
        lines = List.copyOf(lines);  // chép list, chặn aliasing
    }

    public Order withId(long newId) {
        return new Order(newId, customer, lines);   // đơn mới, đơn cũ giữ nguyên
    }
}
```

`order.setTotal(0)` giờ không biên dịch được, vì không còn hàm đó.

## 4. Các cách đã cân nhắc

`Money`, `Quantity`, `CouponCode` là value object nên luôn bất biến. Chỉ `Order` phải chọn, vì entity viết được theo cả
hai kiểu.

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Giữ class có setter | Không phải làm gì | Ai cũng sửa được đơn |
| OOP: class đóng gói, sửa qua method có kiểm tra | Sửa một lần, mọi nơi đang giữ đơn đều thấy | Nơi khác đang giữ cùng đơn có thể bị đổi mà không biết |
| **FP: `record` bất biến, có `withId`** | Không ai sửa được, code ngắn | Quên nhận kết quả của `withId` thì thay đổi mất mà không báo lỗi |

**Chọn cách này vì:** mỗi lệnh đọc đơn từ database lên, dùng rồi bỏ. Không có nơi nào giữ đơn lâu để cần thấy thay đổi,
nên lợi thế của cách OOP không dùng tới. Chi tiết ở [ADR 01](../adr/01-F1-order-bat-bien.md).

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** một giá trị có luật riêng (tiền không âm), hoặc có nhiều tham số cùng kiểu `long`, `String` dễ
  truyền nhầm.
- **Không nên dùng khi:** giá trị không có luật gì. Tồn kho (`stock`) vẫn là `int`, và không dùng `Quantity` được vì 0
  là tồn kho hợp lệ.
- **Bẫy:**
    - Tưởng `record` là bất biến hoàn toàn. `record` chỉ khóa field; quên `List.copyOf` thì list bên trong vẫn sửa được.
    - `List.copyOf` chép list chứ không chép từng phần tử, nên `OrderLine` cũng phải bất biến.
    - Kiểu riêng không bắt được mọi lần nhầm: đổi chỗ tiền hàng và tiền giảm vẫn biên dịch, vì cả hai cùng là `Money`.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Thêm vào giỏ số lượng 0 hoặc âm | `OK` | `ERROR INVALID_QUANTITY` |
| Thêm sản phẩm giá âm | `OK` | `ERROR INVALID_PRICE` |
| Setter public của `Order` | 9 | 0 |
| Test không cần database | 0 | 31 |

Cái giá: phải đổi qua lại giữa `Money` và `long` ở mọi chỗ đọc, ghi database.

**Còn mở:** đơn chưa lưu đang mang `id` bằng 0. Đó là một quy ước ngầm, kiểu dữ liệu không nói ra.

## 7. Tự kiểm tra

**Câu 1.** Địa chỉ giao hàng của một đơn là value object hay entity?

<details>
<summary>Đáp án</summary>

Value object. Đổi số nhà là thành địa chỉ khác, và hai địa chỉ giống hệt nhau thì dùng thay cho nhau được.

</details>

**Câu 2.** `record Cart(List<CartItem> items) {}` đã bất biến chưa?

<details>
<summary>Đáp án</summary>

Chưa. Ai giữ list gốc vẫn thêm bớt được. Cần constructor gọi `List.copyOf(items)`, và `CartItem` cũng phải bất biến.

</details>

**Câu 3.** Gọi `order.withId(5);` rồi in `order.id()` thì ra số mấy, nếu ban đầu `id` là 0?

<details>
<summary>Đáp án</summary>

Ra 0. `withId` trả về đơn mới, mà dòng đó không nhận kết quả. Phải viết `order = order.withId(5);`.

</details>

**Câu 4.** Có nên tạo kiểu `CustomerName` bọc quanh `String` không?

<details>
<summary>Đáp án</summary>

Chỉ nên khi tên có luật riêng (độ dài, ký tự cấm) hoặc hay bị truyền nhầm với chuỗi khác. Không thì chỉ thêm việc bọc và
mở.

</details>
