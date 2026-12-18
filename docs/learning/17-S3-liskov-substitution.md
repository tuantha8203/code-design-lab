# Learning — S3. Liskov Substitution

> **Plan:** [../plans/17-S3-liskov-substitution.md](../plans/17-S3-liskov-substitution.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Kiểu con phải giữ đúng hợp đồng của kiểu cha: không đòi đầu vào chặt hơn, không trả kết quả lỏng hơn, không ném lỗi người gọi không ngờ tới.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** thay class này bằng class khác cùng interface thì người gọi không nhận ra.
    - Compiler chỉ kiểm tra tên hàm và kiểu dữ liệu. Lời hứa về cách cư xử thì phải tự viết ra và tự kiểm tra.
    - Class con không đòi đầu vào chặt hơn, không trả kết quả lỏng hơn, không ném lỗi người gọi không ngờ tới.
    - Contract test: viết lời hứa thành một bộ test, rồi chạy cho mọi class.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một implementation mới.
    - Kế thừa bộ test chung là biết ngay nó có giữ lời không, người gọi không phải sửa.
    - Bản giả trong test giữ đúng lời hứa thì unit test xanh mới đáng tin.
- **Bẫy khi dùng quá đà:**
    - Hứa cả những thứ người gọi không cần, làm class mới bị trói vô ích.
    - Cho bộ test chung xanh bằng `if` theo từng class: lúc đó hợp đồng đã vỡ.

## Trước và sau

CR5 đã làm lại ở P3, số liệu nằm trong [learning của P3](16-P3-adapter.md). S3 không đổi code chạy thật, nên bảng này đo thứ khác.

| Chỉ số | Trước S3 | Sau S3 |
| --- | --- | --- |
| Cổng thanh toán được kiểm tra theo hợp đồng | 0 trên 3 | 3 trên 3 |
| Bản `CouponRepository` được kiểm tra theo hợp đồng | 0 trên 2 | 2 trên 2 |
| Thêm trùng mã ở bản in-memory | Lặng lẽ ghi đè | Ném `RepositoryException` như bản JDBC |
| Kiểm tra một cổng mới có giữ lời không | Viết lại từ đầu | 1 class kế thừa `PaymentGatewayContract` |

## Điều học được (sau khi refactor)

- **Đúng hay sai là do hợp đồng.** QuickPay ném lỗi với 0đ không phải vi phạm, vì hợp đồng ghi "lớn hơn 0". Phải viết hợp đồng
  ra trước rồi mới nói được ai vi phạm.
- **Bản giả cũng là một implementation.** Nó sai hợp đồng thì unit test xanh không nói lên điều gì.
- **Sửa bản giả thì lộ ra test cũ dựa vào chỗ sai.** Test đơn tối thiểu trong `PricingServiceTest` thêm `SALE10` hai lần, việc mà
  database không cho phép. Tôi tách nó thành hai test.
- **Thứ không hứa thì không test.** Bộ test chung không thử 0đ, vì hai cổng được quyền khác nhau ở đó.
- **`UnsupportedOperationException` là dấu hiệu interface quá rộng.** Tách `Refundable` ra thì compiler bắt lỗi thay vì khách hàng.

## Câu hỏi còn mở

- `coupon add` trùng mã báo `INTERNAL_ERROR`, vì không ai kiểm tra trước. Có nên có mã lỗi riêng không?
- Các bản in-memory khác (giỏ hàng, sản phẩm, đơn hàng) chưa có contract test. Ví dụ bản in-memory vẫn cho thêm vào giỏ một SKU
  không tồn tại.
- Thử lại khi cổng lỗi thì dùng `paymentRef` cũ hay mới? QuickPay không chống trừ tiền hai lần. (P5)
