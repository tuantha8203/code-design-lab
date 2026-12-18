# Learning — P4. Composite

> **Plan:** [../plans/12-P4-composite.md](../plans/12-P4-composite.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Một nhóm object được dùng giống hệt một object.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** một nhóm object được dùng y hệt một object, vì cả hai cùng cài một interface.
    - `CombinedDiscount` cũng là một `Discount`. Người gọi chỉ gọi `apply`, không biết bên trong có mấy mã.
    - Làm được vì `apply` nhận và trả cùng kiểu `PriceBreakdown`: kết quả của mã này là đầu vào của mã sau.
- **Nó làm loại thay đổi nào rẻ đi:** từ "một" thành "nhiều". Người gọi không phải sửa, và không có `if (một mã) ... else
  (hai mã) ...` ở mọi nơi.
- **Bẫy khi dùng quá đà:**
    - Dùng khi không bao giờ có nhiều phần tử.
    - Cố dùng khi giữa các phần tử còn việc khác phải làm. CR3 cần kiểm tra luật giữa hai lần giảm, nên một vòng lặp thường
      hợp hơn.
    - Để luật kết hợp (mã nào đi được với mã nào) lẫn vào phần tính giá.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa khi làm CR3 | 6 | 29 (10 file test) |
| Dòng đổi trong code cũ | +145 -56 | +121 -51 |
| Bản sao của 5 luật áp mã | 4 | 1 |
| Chỗ phải sửa khi thêm luật thứ sáu | 4 | 1 |
| Bug sinh ra khi làm CR3 | 0 | 0 |
| Thời gian làm CR3 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Học một pattern gồm cả việc biết khi nào nó không vừa.** `CombinedDiscount` chạy tốt khi chỉ cần giảm liên tiếp. CR3 cần
  kiểm tra luật xen giữa, và câu hỏi "nhóm này thuộc nhóm nào?" cũng không trả lời được. Một vòng lặp thì làm được cả hai.
- **Giữ lại ý tưởng, bỏ hình thức.** Thứ đáng giá của Composite là người gọi không phân biệt một hay nhiều. Danh sách cho phép
  rỗng đạt được điều đó, và bỏ luôn được `null`.
- **Refactor không làm mọi thay đổi rẻ đi.** Từ "một mã" thành "nhiều mã" là đổi một giả định nằm ở mọi tầng, nên vẫn phải
  sửa 14 file code cũ. Các plan trước chỉ làm rẻ việc thêm loại mã và thêm luật.
- **Luật tổ hợp đặt trong constructor** của `CouponCombination`, nên không ai tạo được một tổ hợp sai để đưa vào tính giá.
- **Đổi chỗ đọc và chỗ ghi cùng một lượt** thì không có lúc nào tính năng cũ bị hỏng hàng loạt như bản thô.
- **Migration cũng cần test.** Các test khác đều bắt đầu từ database trống, nên không thể thấy đơn cũ bị mất mã. Bỏ bước chép
  dữ liệu thì `OrderCouponsMigrationTest` đỏ.

## Câu hỏi còn mở

- `PercentDiscount` ghi đè `discount` thay vì cộng thêm. Hiện đúng vì mỗi đơn chỉ có một mã giảm tiền. Cho hai mã giảm tiền
  thì phải sửa.
- `group()` là thao tác thứ hai trên `Discount`. ADR 04 nói xem lại khi có từ hai thao tác mới, giờ đã có một.
- Khi nào thì xóa cột `orders.coupon_code`?
