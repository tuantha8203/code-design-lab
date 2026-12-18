# ADR 01. `Order` là `record` bất biến

> **Plan:** [F1. Bất biến và value object](../plans/02-F1-bat-bien-va-value-object.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận

## Bối cảnh

`Order` có setter public cho mọi field, nên code nào cũng sửa được. Chỗ duy nhất gọi setter là
`order.setId(orderId)` trong `checkout`, vì đơn được tạo với id `0` rồi database mới sinh id thật.

`Order` là entity: đổi trạng thái thì đơn #1 vẫn là đơn #1. Nhưng entity viết được cả bằng OOP lẫn FP, nên phải xem nó
được dùng thế nào:

- Mỗi lệnh đọc đơn từ database lên, dùng rồi bỏ. Không nơi nào giữ `Order` sau khi lệnh chạy xong.
- `order ship` và `order complete` chạy thẳng `UPDATE` bằng SQL, không sửa object.
- Không có lệnh nào thêm hàng vào đơn đã đặt.

## Các phương án

| | OOP | FP |
|---|---|---|
| Hình dạng | class, field `private`, sửa qua method có kiểm tra | `record`, mỗi thay đổi trả về đơn mới |
| Gán id | `order.assignId(id)`, chỉ cho gọi một lần | `order = order.withId(id)` |
| Bug chung list | Không bị, nếu chép list | Không bị, nếu chép list |
| Bẫy riêng | Nơi khác giữ cùng con trỏ thì thấy thay đổi | Quên nhận kết quả thì thay đổi bị mất, không báo lỗi |
| So sánh hai đơn | Theo con trỏ, muốn khác phải tự viết `equals` | Theo toàn bộ field, có sẵn |

Ba bản `Order` rút gọn (hở, OOP, FP) nằm trong `OrderAliasingTest`, chạy cùng một kịch bản. Spec yêu cầu mỗi phương án
một nhánh git; ở đây chúng đặt cạnh nhau trong một file test, vì plan này chỉ commit khi đã làm xong.

## Quyết định

Chọn **FP**: `Order` là `record`, constructor dùng `List.copyOf`, gán id bằng `withId`.

Lý do: đơn được đọc lên, dùng rồi bỏ, nên lợi thế chính của OOP (sửa một chỗ, mọi nơi đang giữ con trỏ đều thấy) không
dùng tới. Trạng thái thật nằm ở database. `Order` cũng cùng kiểu với `OrderLine`, `CartItem`, `Money`.

`Money`, `Quantity`, `CouponCode` không cần bàn: chúng là value object, nên luôn bất biến.

## Cái giá

- Constructor có 10 tham số, trong đó 4 tham số `Money` đứng liền nhau, dễ truyền nhầm. Plan P2 (Builder) chỉ
  chữa phần này trong test; trong code chính, có thể cho `Order` giữ một `PriceBreakdown` thay cho 4 `Money` rời.
- Mỗi method `withXxx` phải gọi lại constructor đó.
- `equals` so mọi field, nên đơn #1 lúc `PAID` và lúc `SHIPPING` là khác nhau. Muốn hỏi "cùng một đơn không" thì so `id`.
- Id `0` vẫn mang nghĩa "chưa lưu", giờ chỉ còn trong một dòng của `checkout`.

## Khi nào xem lại

- Đơn được giữ lâu trong bộ nhớ và bị sửa nhiều lần.
- Tới plan 20 (State) và plan 21 (F7), khi vòng đời đơn có luật chuyển trạng thái.
