# Thuật ngữ code smell

**Code smell** ("mùi" của code) là dấu hiệu cho thấy thiết kế có thể đang có vấn đề. Code vẫn chạy đúng, nhưng sửa thì
khó và dễ sai.

- **Khác bug:** bug là chạy sai. Smell là chạy đúng mà khó sửa.
- **Smell không phải lúc nào cũng phải chữa.** Giống nghe mùi khét trong bếp: phải đi xem, nhưng có khi chỉ là bánh mì
  nướng. Chữa khi nó làm một lần sửa thật sự tốn công.

Số lần gặp bên dưới lấy từ [nhật ký đau](nhat-ky-dau.md), đếm trên 13 yêu cầu thay đổi làm với bản code đầu tiên.

## Tra nhanh

| Bạn đang thấy | Tên smell | Số lần gặp |
| --- | --- | --- |
| Cùng một luật viết ở hai nơi | [Duplicated Code](#duplicated-code-code-lặp) | 11 |
| Một thay đổi nhỏ phải sửa nhiều file | [Shotgun Surgery](#shotgun-surgery-sửa-một-việc-phải-chạm-nhiều-nơi) | 8 |
| `long`, `String`, `long[]` dùng cho mọi thứ | [Primitive Obsession](#primitive-obsession-lạm-dụng-kiểu-cơ-bản) | 8 |
| `if` hoặc `switch` theo loại, lặp ở nhiều hàm | [Switch Statements](#switch-statements-rẽ-nhánh-theo-loại) | 6 |
| Một class bị sửa vì nhiều lý do không liên quan | [Divergent Change](#divergent-change-một-class-đổi-vì-nhiều-lý-do) | 6 |
| Hàm dài, phải cuộn mới đọc hết | [Long Method](#long-method-hàm-quá-dài) | 3 |
| Hàm nhận quá nhiều tham số | [Long Parameter List](#long-parameter-list-quá-nhiều-tham-số) | 3 |
| Class con không dùng được những gì nó kế thừa | [Refused Bequest](#refused-bequest-từ-chối-của-thừa-kế) | 2 |
| Class này biết quá rõ chuyện bên trong class kia | [Inappropriate Intimacy](#inappropriate-intimacy-biết-quá-nhiều-về-nhau) | 2 |
| Class ôm quá nhiều thứ | [Large Class](#large-class-class-quá-lớn) | 2 |
| Cùng tham số mà mỗi lần chạy ra một kết quả | [Hidden Dependency](#hidden-dependency-phụ-thuộc-ẩn) | 1 |
| Hai class làm cùng việc nhưng cách gọi khác nhau | [Alternative Classes](#alternative-classes-with-different-interfaces-cùng-việc-khác-cách-gọi) | 1 |
| Field chỉ có nghĩa trong vài trường hợp | [Temporary Field](#temporary-field-field-lúc-có-nghĩa-lúc-không) | 1 |

## Nhóm 1: sửa một chỗ, kéo theo chỗ khác

### Duplicated Code (code lặp)

- **Là gì:** cùng một kiến thức được viết ở nhiều nơi.
- **Ví dụ trong dự án:** luật áp mã giảm giá có một bản ở `cart show`, một bản ở `checkout`. Bản thứ nhất thiếu hai luật,
  nên khách thấy được giảm ở giỏ, tới lúc thanh toán lại bị từ chối.
- **Vì sao hại:** sửa một bản, quên bản kia, và không có gì báo.
- **Cách chữa:** gom về một chỗ rồi cùng gọi. Xem [Single Responsibility](learning/03-S1-single-responsibility.md).
- **Dễ nhầm với:** code giống nhau tình cờ. Hai luật khác nhau cùng viết `value >= 18` thì cứ để riêng.

### Shotgun Surgery (sửa một việc phải chạm nhiều nơi)

- **Là gì:** một yêu cầu bắt bạn sửa vặt ở rất nhiều file. Tên gọi lấy từ súng săn: một phát đạn, viên văng khắp nơi.
- **Ví dụ trong dự án:** thêm ghi log, thử lại và cache phải sửa 35 chỗ, dù không có tính năng bán hàng nào mới.
- **Vì sao hại:** sót một chỗ là có bug.
- **Cách chữa:** gom phần hay đổi cùng nhau về một nơi. Với log và thử lại thì dùng lớp bọc, xem
  [Decorator](learning/18-P5-decorator.md).

### Divergent Change (một class đổi vì nhiều lý do)

- **Là gì:** nhiều yêu cầu không liên quan đều phải sửa cùng một class.
- **Ví dụ trong dự án:** `PaymentService` làm bốn việc: chọn cổng, giả lập kết quả, thử lại, ghi log. Đổi việc nào cũng
  phải mở nó.
- **Vì sao hại:** sửa việc này dễ làm hỏng việc kia.
- **Cách chữa:** tách theo lý do thay đổi. Xem [Single Responsibility](learning/03-S1-single-responsibility.md).

**Hai smell trên ngược nhau, nên rất hay bị lẫn:**

| | Số yêu cầu | Số class phải sửa | Hướng chữa |
| --- | --- | --- | --- |
| Shotgun Surgery | Một | Nhiều | Gom lại |
| Divergent Change | Nhiều | Một | Tách ra |

### Switch Statements (rẽ nhánh theo loại)

- **Là gì:** cùng một kiểu `if` hoặc `switch` theo loại, lặp lại ở nhiều hàm.
- **Ví dụ trong dự án:** phí ship có ba hàm, hàm nào cũng hỏi `"EXPRESS"` hay `"PICKUP"`.

```java
if (method.equals("EXPRESS")) { return 40000 + 5000L * totalQuantity; }
if (method.equals("PICKUP")) { return 0; }
return 30000;              // quên thêm cách giao mới ở đây thì khách bị tính 30.000đ, không ai báo
```

- **Vì sao hại:** thêm một loại là phải nhớ sửa mọi hàm.
- **Cách chữa:** mỗi loại một class tự trả lời. Xem [Strategy](learning/15-P7-strategy.md) và
  [Open/Closed](learning/09-S2-open-closed.md).
- **Không phải `switch` nào cũng là smell.** Một `switch` duy nhất ở nơi tạo object, hoặc `switch` trên `enum` không có
  `default` để compiler nhắc khi thiếu, đều tốt. `OrderStatus` và `DiscountFactory` đang dùng như vậy.

## Nhóm 2: phình to

### Long Method (hàm quá dài)

- **Là gì:** một hàm làm quá nhiều bước, phải đọc hết mới hiểu.
- **Ví dụ trong dự án:** `checkout` kiểm tra giỏ, tính tiền, kiểm tra mã, thu tiền, lưu đơn, trừ kho, gửi email. Ban đầu
  khoảng 70 dòng, và mỗi yêu cầu mới lại làm nó dài thêm.
- **Dấu hiệu:** phải viết comment kiểu "bước 3: ..." để chia đoạn.
- **Cách chữa:** tách từng đoạn thành hàm hoặc class có tên. Các bước kiểm tra thì xếp thành chuỗi, xem
  [Chain of Responsibility](learning/14-P9-chain-of-responsibility.md). Việc phụ ở cuối thì thành người nghe, xem
  [Observer](learning/22-P11-observer.md).

### Large Class (class quá lớn)

- **Là gì:** một class biết và làm quá nhiều thứ. Nặng hơn nữa thì gọi là God class.
- **Ví dụ trong dự án:** `ShopController` chứa mọi lệnh trong một chuỗi `if` và phải cầm mọi service.
- **Cách chữa:** tách theo nhóm việc. Ở đây mỗi nhóm lệnh thành một class, xem [Command](learning/26-P13-command-tuy-chon.md).
- **Khác Divergent Change:** Large Class nói về kích thước, Divergent Change nói về lý do bị sửa. Class lớn thường mắc cả hai.

### Long Parameter List (quá nhiều tham số)

- **Là gì:** hàm hoặc constructor nhận nhiều tham số tới mức khó nhớ thứ tự.
- **Ví dụ trong dự án:** constructor của `Order` từng có 11 tham số, nhiều số tiền đứng cạnh nhau, đổi chỗ vẫn biên dịch.
- **Cách chữa:** gom những thứ luôn đi cùng nhau thành một object. Bốn số tiền đã gom thành `PriceBreakdown`. Trong test
  thì dùng [Builder](learning/06-P2-builder.md).

## Nhóm 3: dữ liệu không nói rõ ý nghĩa

### Primitive Obsession (lạm dụng kiểu cơ bản)

- **Là gì:** dùng `long`, `int`, `String` hoặc mảng cho những thứ có ý nghĩa và luật riêng.
- **Ví dụ trong dự án:** tiền là `long` nên âm cũng được. Giỏ hàng trả về `long[]`, phải nhớ `result[2]` là phí ship.
  Trạng thái đơn là chuỗi `"PAID"`, gõ sai vẫn biên dịch.
- **Vì sao hại:** compiler không giúp được gì, mỗi nơi phải tự kiểm tra.
- **Cách chữa:** tạo kiểu riêng: `Money`, `Quantity`, `OrderStatus`. Xem
  [Value object](learning/02-F1-bat-bien-va-value-object.md).

### Temporary Field (field lúc có nghĩa, lúc không)

- **Là gì:** field chỉ được dùng trong một vài trường hợp, còn lại thì bỏ không.
- **Ví dụ trong dự án:** `downRemaining` của `PaymentService`, số lần cổng thanh toán còn phải giả vờ lỗi. Nó chỉ có nghĩa
  khi đang ở chế độ `"down"`.
- **Vì sao hại:** người đọc phải tự tìm ra lúc nào nó có giá trị thật.
- **Cách chữa:** chuyển field và code dùng nó sang class riêng. Ở đây là `PaymentSimulator`.

### Hidden Dependency (phụ thuộc ẩn)

- **Là gì:** hàm dùng một thứ mà nhìn tham số không thấy.
- **Ví dụ trong dự án:** `LocalDate.now()` nằm giữa luật kiểm tra hạn mã. Cùng một mã, hôm nay dùng được, mai thì không, và
  test không điều khiển được.
- **Cách chữa:** đưa nó ra ngoài: truyền `Clock` qua constructor, hoặc truyền ngày vào tham số. Xem
  [Dependency Inversion](learning/04-S5-dependency-inversion.md) và
  [Hàm thuần](learning/07-F3-ham-thuan-functional-core-imperative-shell.md).

## Nhóm 4: quan hệ giữa các class

### Inappropriate Intimacy (biết quá nhiều về nhau)

- **Là gì:** class này phụ thuộc vào chuyện riêng của class kia.
- **Ví dụ trong dự án:** test tính giá phải biết `showCart` gọi đúng năm hàm nào của kho dữ liệu. Gộp hai câu truy vấn làm
  một là test vỡ, dù số tiền không đổi.
- **Cách chữa:** chỉ nói chuyện qua những gì class kia công khai hứa. Ở đây là tách phần tính giá thành
  [hàm thuần](learning/07-F3-ham-thuan-functional-core-imperative-shell.md), test chỉ đưa số vào và so kết quả.

### Refused Bequest (từ chối của thừa kế)

- **Là gì:** class con kế thừa những thứ mà nó không dùng hoặc không làm được.
- **Ví dụ trong dự án:** class giả trong test kế thừa class đọc database thật, gọi `super(null)`, rồi ghi đè vài hàm. Sau đó
  `showCart` gọi thêm một hàm chưa ghi đè, và 8 trên 9 test hỏng với `NullPointerException`.
- **Cách chữa:** cài một interface thay vì kế thừa class thật, thiếu hàm là không biên dịch được. Xem
  [Dependency Inversion](learning/04-S5-dependency-inversion.md) và
  [Liskov Substitution](learning/17-S3-liskov-substitution.md).

### Alternative Classes with Different Interfaces (cùng việc, khác cách gọi)

- **Là gì:** hai class làm cùng một việc nhưng tên hàm và kiểu trả về khác nhau, nên không thay cho nhau được.
- **Ví dụ trong dự án:** FakePay trả kết quả ngay, QuickPay thì gọi lại qua callback kèm mã số 0 hoặc 51.
- **Cách chữa:** cho cả hai theo cùng một interface. Thứ không sửa được thì bọc lại, xem
  [Adapter](learning/16-P3-adapter.md).

## Thêm bốn smell hay gặp

Nhật ký không ghi tên các smell này, nhưng dự án đều từng có.

### Data Clumps (dữ liệu luôn đi thành cụm)

- **Là gì:** vài giá trị lúc nào cũng xuất hiện cùng nhau.
- **Ví dụ:** tạm tính, tiền giảm, phí ship, tổng. Chữa bằng cách gom thành `PriceBreakdown`.

### Feature Envy (thèm dữ liệu của class khác)

- **Là gì:** một đoạn code dùng dữ liệu của class khác nhiều hơn của chính nó.
- **Ví dụ:** lấy `coupon.getValue()`, `coupon.getMaxDiscount()` ra rồi tự tính tiền giảm. Chữa bằng cách để mỗi loại mã tự
  tính.

### Dead Code (code chết)

- **Là gì:** code không ai gọi, cột không ai đọc.
- **Ví dụ:** bốn hàm `set...` của `Product`. Chữa bằng cách xóa, vì git vẫn giữ bản cũ.

### Speculative Generality (phòng xa quá mức)

- **Là gì:** thêm interface, tham số hoặc lớp trung gian cho một nhu cầu chưa có.
- **Ví dụ:** interface `OrderHistory` chỉ có một hàm, một bản cài đặt, một nơi dùng. Xem
  [Gỡ phần thừa](learning/27-Z1-go-phan-thua.md).

## Gặp smell thì làm gì

1. **Gọi tên nó.** Có tên thì tra được cách chữa và nói chuyện với người khác được.
2. **Hỏi nó đã gây đau chưa.** Bao nhiêu chỗ phải sửa, có sinh bug không? Chưa đau thì ghi lại rồi để đó.
3. **Có test rồi mới sửa.** Xem [Lưới an toàn](learning/01-NT1-luoi-an-toan.md).
4. **Sửa từng bước nhỏ,** không vừa chữa smell vừa thêm tính năng.

## Tự kiểm tra

**Câu 1.** Đổi tên một loại mã giảm giá phải sửa 7 file. Đây là Shotgun Surgery hay Divergent Change?

<details>
<summary>Đáp án</summary>

Shotgun Surgery: một yêu cầu, nhiều nơi phải sửa.

</details>

**Câu 2.** `void createUser(String name, String email, String phone, String street, String city, String zip)` có những
smell nào?

<details>
<summary>Đáp án</summary>

Ba cái: Long Parameter List (sáu tham số), Primitive Obsession (mọi thứ đều là `String`, đổi chỗ vẫn biên dịch), và Data
Clumps (`street`, `city`, `zip` luôn đi cùng nhau, nên gom thành `Address`).

</details>

**Câu 3.** `OrderStatus.next()` có một `switch` theo trạng thái. Có phải smell Switch Statements không?

<details>
<summary>Đáp án</summary>

Không. Nó chỉ có ở một nơi, và không có `default` nên thêm trạng thái mà quên là không biên dịch được. Smell là khi cùng
một `switch` lặp lại ở nhiều hàm.

</details>

**Câu 4.** Một hàm dài 80 dòng, ba năm nay chưa ai phải sửa. Có nên tách ngay không?

<details>
<summary>Đáp án</summary>

Chưa cần. Nó có smell nhưng chưa gây đau. Đợi lần tới phải sửa nó rồi tách, lúc đó mới biết nên tách theo hướng nào.

</details>
