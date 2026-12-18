# P9. Chain of Responsibility

> **Plan:** [14-P9-chain-of-responsibility](../plans/14-P9-chain-of-responsibility.md) · **Nhóm:** Design pattern

**Nhớ một câu:** xếp các bước kiểm tra thành một hàng, đi lần lượt và dừng ở bước đầu tiên chặn lại.

## 1. Vấn đề

Trước khi trừ tiền phải kiểm tra nhiều thứ, và bên kinh doanh vừa yêu cầu thêm bốn luật: cửa hàng đang bảo trì, khách bị
khóa, giới hạn số lượng mỗi sản phẩm, đơn đầu tiên không quá 3 triệu.

Bản code đầu tiên gắn từng luật vào `checkout`:

```java
public Order checkout(String customer, String[] couponCodes) {
    checkShopOpen();
    // lấy giỏ, báo lỗi nếu rỗng
    checkNotBlocked(customer);
    checkQuantityLimits(items);
    // ... 80 dòng kiểm tra kho, mã và tính tiền ...
    checkFirstOrderLimit(customer, total);
    // thanh toán
}
```

- Muốn biết khách thấy lỗi nào trước phải đọc hết hàm.
- Mỗi luật mới là thêm một lần mở hàm đang thu tiền ra sửa.

## 2. Khái niệm chính

### Chain of Responsibility (chuỗi xử lý)

- **Là gì:** yêu cầu đi qua một hàng các bước. Mỗi bước hoặc cho qua, hoặc chặn lại. Bị chặn thì các bước sau không
  chạy.
- **Ví dụ:** vào sân bay: kiểm vé, kiểm hộ chiếu, soi hành lý. Không có vé thì không ai soi hành lý của bạn.
- **Hai cách viết:** trong sách thường mỗi bước giữ bước kế tiếp và tự gọi nó. Ở đây đơn giản hơn: một danh sách và một
  vòng lặp. Ý tưởng như nhau.
- **Dễ nhầm với:** [Specification](13-P8-specification.md). Bên đó gom mọi lý do và ghép tự do. Ở đây thứ tự là quan
  trọng, và dừng sớm.

### Handler (một mắt xích)

- **Là gì:** object làm đúng một bước trong chuỗi. Trong dự án gọi là `CheckoutRule`.
- **Lợi ích:** mỗi luật tự giữ thứ nó cần. Luật "khách bị khóa" giữ kho khách hàng, nên `checkout` không cần biết tới
  kho đó.

## 3. Áp dụng trong dự án

Một luật trông như sau, nằm trong `service/checkout/`:

```java
public interface CheckoutRule<T> {
    void check(T request);               // không cho qua thì ném ShopException
}

public class ShopOpenRule implements CheckoutRule<CheckoutRequest> {
    public void check(CheckoutRequest request) {
        if (shopStatus.isMaintenance()) {
            throw new ShopException(ErrorCode.SHOP_CLOSED);
        }
    }
}
```

Cả thứ tự nằm ở một danh sách trong `Main`:

```java
new CheckoutRules(
        List.of(new ShopOpenRule(shopStatus),              // chạy trước khi tính giá
                new CartNotEmptyRule(),
                new CustomerNotBlockedRule(customerRepository),
                new QuantityLimitRule(productRepository),
                new InStockRule(productRepository)),
        List.of(new FirstOrderLimitRule(...)));            // chạy sau khi tính giá
```

Quay lại tình huống ở mục 1: `checkout` chỉ gọi `checkoutRules.check(...)`. Thêm bốn luật mà `OrderService` không đổi
dòng nào, và đọc danh sách là thấy ngay thứ tự báo lỗi.

**Vì sao có hai chuỗi:** luật "đơn đầu tiên không quá 3 triệu" cần tổng tiền, mà tổng tiền chỉ có sau khi tính giá. Hai
chuỗi nhận hai kiểu khác nhau (`CheckoutRequest` và `PricedCheckout`), nên đặt nhầm chuỗi là không biên dịch được.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Gọi từng hàm trong `checkout` | Ít file | Thứ tự nằm rải rác, thêm luật phải sửa `checkout` |
| Một chuỗi duy nhất | Một danh sách | Các luật đầu nhận tổng tiền còn rỗng |
| **Hai chuỗi, trước và sau khi tính giá** | `checkout` không đổi khi thêm luật | Mỗi luật một file |

**Chọn cách này vì:** luật kiểu này còn được thêm nữa, mỗi luật cần một nguồn dữ liệu khác nhau, và thứ tự là một phần
của yêu cầu.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** nhiều bước kiểm tra có thứ tự, hay thêm bớt, mỗi bước cần dữ liệu riêng.
- **Không nên dùng khi:** chỉ có hai bước cố định. `if` là đủ.
- **Bẫy:** đổi chỗ hai dòng trong danh sách là đổi lỗi khách thấy, mà compiler không nhắc. Phải có test cho thứ tự.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Dòng thêm vào `OrderService` khi thêm bốn luật | 49 | 0 |
| Nơi phải đọc để biết thứ tự | 3 chỗ trong `checkout` | 1 danh sách trong `Main` |
| Số file phải sửa hoặc thêm | 10 | 21 |

Số file tăng gấp đôi. Đổi lại, hàm thu tiền không bị động tới.

**Còn mở:** luật mã giảm giá chạy giữa hai chuỗi, nên danh sách trong `Main` chưa phải toàn bộ thứ tự.

## 7. Tự kiểm tra

**Câu 1.** Khách bị khóa và sản phẩm cũng hết hàng. Khách thấy lỗi nào?

<details>
<summary>Đáp án</summary>

`CUSTOMER_BLOCKED`, vì luật đó đứng trước `InStockRule` trong danh sách và chuỗi dừng ở luật đầu tiên chặn.

</details>

**Câu 2.** Cùng là "một loạt điều kiện", sao bốn luật áp mã giữ `if` còn ở đây tách thành object?

<details>
<summary>Đáp án</summary>

Bốn luật áp mã ít đổi và dùng chung một nguồn dữ liệu. Ở đây mỗi luật cần một nguồn riêng, và có yêu cầu thật đòi chen
thêm luật vào giữa.

</details>

**Câu 3.** Một bước trong chuỗi vừa kiểm tra vừa trừ kho. Có ổn không?

<details>
<summary>Đáp án</summary>

Không. Nếu bước sau chặn lại thì kho đã bị trừ rồi. Chuỗi kiểm tra chỉ nên kiểm tra.

</details>
