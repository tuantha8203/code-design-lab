# S1. Single Responsibility

> **Plan:** [03-S1-single-responsibility](../plans/03-S1-single-responsibility.md) · **Nhóm:** SOLID

**Nhớ một câu:** mỗi class chỉ có một nhóm người có lý do yêu cầu sửa nó.

## 1. Vấn đề

Khách xem giỏ với mã `GIAM10` thấy được giảm. Bấm thanh toán với đúng mã đó thì bị từ chối: `COUPON_ALREADY_USED`.

Luật áp mã được chép ở hai nơi, và hai bản đã lệch nhau:

```java
// CartService.showCart: 2 luật
if (LocalDate.now().isAfter(coupon.getExpiresOn())) { ... }
if (subtotal < coupon.getMinOrder()) { ... }

// OrderService.checkout: 4 luật
if (LocalDate.now().isAfter(coupon.getExpiresOn())) { ... }
if (subtotal < coupon.getMinOrder()) { ... }
if (orderRepository.countByCustomerAndCoupon(customer, couponCode) > 0) { ... }
if (orderRepository.countByCoupon(couponCode) >= coupon.getMaxUses()) { ... }
```

Không ai viết sai cả. Người thêm hai luật sau chỉ sửa một nơi, và không có gì nhắc rằng còn nơi thứ hai.

`checkout` còn ôm việc của nhiều bên: khuyến mãi, kho, giao hàng, thanh toán, chăm sóc khách. Đổi một luật khuyến mãi
phải mở đúng hàm đang thu tiền và trừ kho.

## 2. Khái niệm chính

### Single Responsibility Principle (nguyên tắc một trách nhiệm)

- **Là gì:** một class chỉ nên có một lý do để thay đổi, tức là chỉ phục vụ yêu cầu của một nhóm người.
- **Ví dụ:** class tính khuyến mãi chỉ bị sửa khi bên khuyến mãi yêu cầu. Bên kho đổi luật thì không phải mở nó.
- **Dễ nhầm với:** "một class chỉ làm một việc" hoặc "class phải thật nhỏ". Số việc không quan trọng bằng **ai** yêu cầu
  sửa.

### Trách nhiệm

- **Là gì:** một mảng kiến thức thuộc về một nhóm người, ví dụ "luật khuyến mãi".
- **Cách tìm:** hỏi từng đoạn code "ai sẽ yêu cầu sửa chỗ này?". Hai đoạn có hai câu trả lời khác nhau là hai trách
  nhiệm.
- **Dễ nhầm với:** một bước xử lý. Kiểm tra mã và tính tiền giảm là hai bước, nhưng cùng do bên khuyến mãi yêu cầu, nên
  ở chung một class.

### Lặp kiến thức

- **Là gì:** cùng một luật được viết ở nhiều nơi. Đây là mặt kia của nguyên tắc: một luật cũng chỉ nên có một chỗ ở.
- **Dễ nhầm với:** code trông giống nhau tình cờ. Hai đoạn giống nhau nhưng do hai nhóm người yêu cầu sửa thì để riêng,
  vì sau này chúng sẽ khác nhau.

## 3. Áp dụng trong dự án

Mọi thứ về giá và mã chuyển vào `service/PricingService.java`. Cả hai nơi cùng gọi nó (rút gọn):

```java
public class PricingService {
    public PriceBreakdown price(String customer, List<OrderLine> lines, CouponCode couponCode) {
        // tạm tính, đủ 4 luật áp mã, tiền giảm, phí ship
    }
}

// CartService.showCart
return pricingService.price(customer, lines, couponCode);

// OrderService.checkout
PriceBreakdown price = pricingService.price(customer, lines, couponCode);
```

Quay lại tình huống ở mục 1: giờ xem giỏ với mã `GIAM10` đã dùng thì báo `COUPON_ALREADY_USED` ngay từ đầu. Thêm luật
thứ năm chỉ sửa một chỗ, và hai lệnh không thể lệch nhau nữa.

Các file sau của bộ tài liệu này còn chia nhỏ `PricingService` thêm, nhưng ý "một chỗ cho luật khuyến mãi" giữ nguyên.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Giữ hai bản, nhớ sửa cả hai | Không phải làm gì | Quên là lệch, và đã quên rồi |
| Tách theo bước: `Validator`, `Calculator`, `Saver` | Class nào cũng nhỏ | Đổi một luật khuyến mãi phải mở cả ba |
| **Tách theo người yêu cầu: `PricingService`** | Đổi luật khuyến mãi chỉ mở một class | Lần đầu phải sửa nhiều chỗ để chuyển code |

**Chọn cách này vì:** thứ hay thay đổi là luật khuyến mãi, nên mọi phần của nó cần ở cùng một nơi.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** một class bị sửa vì nhiều lý do không liên quan, hoặc một luật nằm ở nhiều nơi.
- **Không nên dùng khi:** phần định tách quá nhỏ và chưa thay đổi bao giờ. Phí ship lúc này chỉ là con số 30.000, chưa
  đáng một class.
- **Bẫy:** tách thành nhiều class nhỏ rồi tưởng là xong. Nếu một yêu cầu vẫn phải mở cả ba class thì tách chưa đúng chỗ.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số bản của luật áp mã | 2 | 1 |
| Số chỗ phải sửa khi thêm một luật mã | 2 | 1 |
| `cart show` và `checkout` cùng kết quả về mã | Không | Có |
| Số chỗ phải sửa ở lần chuyển này | 5 | 12 |

Dòng cuối là cái giá: riêng lần này tốn hơn cách chép thêm hai luật vào bản thiếu. Cái rẻ đi là những lần đổi luật về
sau.

**Còn mở:** `checkout` vẫn điều phối kho, thanh toán và lưu đơn. Hiện xem đó là một việc, "điều phối một lần đặt hàng".

## 7. Tự kiểm tra

**Câu 1.** Class `Report` vừa tính doanh thu vừa định dạng ra PDF. Có vi phạm không?

<details>
<summary>Đáp án</summary>

Thường là có. Kế toán yêu cầu đổi cách tính, còn người khác yêu cầu đổi cách trình bày. Hai nhóm người, hai lý do để
sửa.

</details>

**Câu 2.** Hàm kiểm tra tuổi khách và hàm kiểm tra số năm bảo hành đều viết `value >= 18`. Có nên gộp không?

<details>
<summary>Đáp án</summary>

Không. Chúng giống nhau tình cờ. Một luật đổi thành 21 thì luật kia không đổi theo.

</details>

**Câu 3.** Vì sao tách `Validator`, `Calculator`, `Saver` thường không giúp gì?

<details>
<summary>Đáp án</summary>

Vì đó là tách theo bước xử lý. Một yêu cầu mới như "thêm loại mã" vẫn chạm cả ba bước, nên vẫn phải sửa cả ba class.

</details>
