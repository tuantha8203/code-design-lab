# Learning — P8. Specification

> **Plan:** [../plans/13-P8-specification.md](../plans/13-P8-specification.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Mỗi điều kiện nghiệp vụ là một object, ghép được bằng `and`, `or`, `not`.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** mỗi điều kiện nghiệp vụ là một object, ghép được với nhau thành điều kiện lớn hơn.
    - Điều kiện trở thành dữ liệu: đặt tên được, test riêng được, đưa vào danh sách được.
    - Trả về danh sách lý do không thỏa, thay vì ném lỗi ở lý do đầu tiên.
- **Nó làm loại thay đổi nào rẻ đi:** dùng cùng các điều kiện theo nhiều cách khác nhau.
    - Nơi này cần đủ bốn luật, nơi khác chỉ cần hai.
    - Nơi này cần lỗi đầu tiên, nơi khác cần mọi lý do.
- **Bẫy khi dùng quá đà:**
    - Tách khi các điều kiện luôn chạy cùng nhau, ở một nơi: bốn `if` liền nhau dễ đọc hơn bốn object.
    - `or` và `not` làm mất lý do: `not(còn hạn)` sai thì báo gì cho khách?
    - Quên rằng thứ tự các điều kiện là một phần của yêu cầu.

## Trước và sau

Code thật không đổi, nên bảng này so hai cách trong `CouponRuleStylesTest`.

| Chỉ số | `checkUsable` (giữ lại) | Specification |
| --- | --- | --- |
| Số dòng, không tính dòng trống và comment | 15 | 24 |
| Thêm luật thứ năm | 1 chỗ: một `if` | 2 chỗ: luật mới và `.and(...)` |
| Lỗi đầu tiên | Có | Có, giống nhau trên cả 16 tổ hợp vi phạm |
| Mã nào áp được cho giỏ này | Có, phải bắt exception | Có |
| Mọi lý do không thỏa | Không | Có |
| Ghép lại một phần các luật | Không | Có |

## Quyết định

**Giữ `checkUsable`, không đưa Specification vào code thật.**

- **Lý do:** nỗi đau gốc (luật bị chép 4 bản) đã được S1 và F3 chữa. Thêm luật mới hiện chỉ tốn một chỗ. Hai khả năng mà
  Specification thêm được thì chưa CR nào cần.
- **Cái giá:** mã sai nhiều điểm thì khách chỉ thấy điểm đầu tiên.
- **Xem lại khi:** cần báo mọi lý do cùng lúc, hoặc có nơi thứ hai chỉ cần một phần các luật, ví dụ admin lọc mã còn hiệu lực.

## Điều học được (sau khi refactor)

- **Interface đáng giá nhất khi có sự lựa chọn lúc chạy.** `Discount` được chọn theo `type`, mỗi lần một loại. Bốn luật này
  luôn chạy cùng nhau, nên tách ra chưa được gì.
- **Nỗi đau có thể đã được chữa bởi plan khác.** Trước khi áp một pattern, hỏi lại: nỗi đau đó bây giờ còn không?
- **Viết thử rồi mới biết pattern được gì.** Trước khi viết, tưởng `checkUsable` không trả lời được "mã nào áp được cho giỏ
  này". Viết ra thì thấy nó làm được, chỉ kém gọn hơn.
- **So trên mọi tổ hợp thì chắc hơn chọn vài ca.** Bốn luật chỉ có 16 tổ hợp, nên thử hết được cả thứ tự báo lỗi.

## Câu hỏi còn mở

- Các kiểm tra trước khi thanh toán ở CR11 (bảo trì, khách bị khóa, giới hạn số lượng) cũng là một chuỗi điều kiện. Chỗ đó có
  đáng tách thành từng object không? (P9)
