# Learning — S1. Single Responsibility

> **Plan:** [../plans/03-S1-single-responsibility.md](../plans/03-S1-single-responsibility.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Một module chỉ có một lý do để thay đổi, tức là chỉ chịu trách nhiệm trước một nhóm người. "Trách nhiệm" là một mảng kiến thức, không phải một bước xử lý.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** mỗi class chỉ có một nhóm người có lý do yêu cầu sửa nó. Và ngược lại, một luật nghiệp vụ chỉ nằm ở
  một chỗ. "Trách nhiệm" là một mảng kiến thức (luật khuyến mãi, luật kho), không phải một bước xử lý.
- **Nó làm loại thay đổi nào rẻ đi:** đổi luật của một nhóm người.
    - Đổi luật mã giảm giá: sửa một file, không phải nhớ còn bản sao thứ hai. `cart show` và `checkout` không lệch nhau
      được nữa, vì cùng gọi một chỗ.
    - Sửa luật khuyến mãi không phải mở hàm đang thu tiền và trừ kho, nên khó làm hỏng phần không liên quan.
- **Bẫy khi dùng quá đà:**
    - Tách theo bước xử lý (`Validator`, `Calculator`, `Saver`): nhiều class hơn, nhưng đổi một luật vẫn phải mở cả ba.
    - Tách quá sớm: phí ship hiện chỉ là một con số, chưa đáng có một class riêng.

### Ai yêu cầu sửa từng đoạn (trước khi tách)

| Đoạn code | Nhóm người |
| --- | --- |
| `CartService.addToCart`, `removeFromCart` | Bán hàng (giỏ hàng) |
| `CartService.showCart`: kiểm tra mã, tính tiền giảm | Khuyến mãi |
| `checkout`: kiểm tra và trừ kho | Kho |
| `checkout`: kiểm tra mã, tính tiền giảm | Khuyến mãi (bản sao thứ hai) |
| `showCart`, `checkout`: phí ship | Giao hàng |
| `checkout`: thanh toán | Kế toán |
| `checkout`: gửi email | Chăm sóc khách hàng |
| `shipOrder`, `completeOrder` | Giao hàng |

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa khi làm CR2 | 3 | 6 (4 code, 1 test, 1 golden) |
| Số chỗ phải sửa khi làm CR2 | 5 | 12, trả một lần |
| Thời gian làm CR2 (giờ) | không đo | không đo |
| Bug sinh ra khi làm CR2 | 0 | 0 |
| Số bản sao của luật áp mã và công thức tiền giảm | 2 | 1 |
| Số chỗ phải sửa khi thêm luật mã thứ sáu | 2 | 1 |
| `cart show` và `checkout` cùng kết quả về mã | Không | Có |

## Điều học được (sau khi refactor)

- **Code lặp nguy hiểm vì nó lệch nhau trong im lặng.** Không ai viết sai cả: hai luật về lượt dùng được thêm vào một bản,
  và không có gì nhắc rằng còn bản thứ hai.
- **Tách theo người yêu cầu sửa, không theo bước xử lý.** Kiểm tra mã và tính tiền giảm là hai bước, nhưng cùng một nhóm
  người yêu cầu sửa, nên ở chung `PricingService`.
- **Refactor không phải lúc nào cũng rẻ ngay.** Làm lại CR2 tốn 12 chỗ, nhiều hơn 5 chỗ của bản thô. Cái rẻ đi là những
  lần đổi luật sau đó.
- **Tách "đổi cấu trúc" khỏi "đổi hành vi".** Bước gom code giữ file golden y nguyên, nên bước sau golden đổi đúng 2 chỗ
  là biết chắc do sửa bug.

## Câu hỏi còn mở

- Phí ship do bên giao hàng yêu cầu sửa, nhưng đang nằm trong `PricingService`. Khi nào thì đáng tách? (CR10, P7)
- `PricingService` gọi thẳng database và `LocalDate.now()`, nên vẫn chưa viết được unit test. S5 và F3 xử lý tiếp.
- `checkout` vẫn lo kho, thanh toán, lưu đơn và email. Nó chỉ điều phối, hay vẫn ôm quá nhiều việc?
