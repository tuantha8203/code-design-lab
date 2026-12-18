# Learning — F3. Hàm thuần: functional core, imperative shell

> **Plan:** [../plans/07-F3-ham-thuan-functional-core-imperative-shell.md](../plans/07-F3-ham-thuan-functional-core-imperative-shell.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Hàm thuần (cùng đầu vào luôn cho cùng kết quả, không side effect); đẩy I/O ra rìa hệ thống.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** tách việc **lấy dữ liệu** khỏi việc **suy nghĩ trên dữ liệu**.
    - Hàm thuần: cùng đầu vào luôn ra cùng kết quả, không đọc gì thêm (database, đồng hồ), không sửa gì bên ngoài.
    - Functional core, imperative shell: lõi là hàm thuần chứa luật, vỏ đi lấy dữ liệu, gọi lõi, rồi lưu kết quả.
    - Khác với S5. S5 cho phép **thay** database bằng class giả. F3 làm cho phần tính **không cần** database, nên cũng
      không cần class giả.
- **Nó làm loại thay đổi nào rẻ đi:** thay đổi trong luật và phép tính.
    - Thêm một ca test: chỉ là truyền số vào và so kết quả. "Mã đã được dùng" là một con số, không phải một đơn hàng giả.
    - Tìm bug tính sai tiền: có đủ đầu vào là chạy lại được y hệt, không phụ thuộc giờ hay dữ liệu trong database.
    - Đổi cách lấy dữ liệu (gộp query, thêm cache): chỉ sửa vỏ, test của lõi không bị ảnh hưởng.
- **Bẫy khi dùng quá đà:**
    - Vỏ phải lấy hết dữ liệu trước khi biết có cần không. Nếu dữ liệu đó đắt thì đây là cái giá thật.
    - Cố ép mọi thứ thành hàm thuần. Thu tiền, trừ kho, gửi email vốn là side effect, chúng thuộc về vỏ.
    - Tách lõi khi luật chỉ có một dòng: thêm class và kiểu dữ liệu mà không được gì.

## Trước và sau

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Class giả để test luật mã và phép tính | 2 (86 dòng) | 0 |
| Unit test cho luật mã và phép tính | 10 | 30 (20 cho lõi, 10 test cũ qua vỏ) |
| Thời gian chạy 20 test của lõi | — | khoảng 0,1 giây |
| Query khi mã hết hạn | 1 | 3 |
| Thử phá lõi mà test của lõi bắt được | — | 4 / 4 |
| `cart show`, `checkout` phải sửa | — | 0 dòng |
| Thời gian làm CR4 (giờ) | không đo | không đo |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** FP. Lõi thuần `PriceCalculator`, vỏ `PricingService`.
- **Câu hỏi quyết định lựa chọn:** có cần test nhanh và nhiều ca mà không dựng hạ tầng không? Và dữ liệu cần dùng có ít và
  biết trước không? Ở đây cả hai đều có.
- **ADR:** [`docs/adr/02-F3-tinh-gia-la-ham-thuan.md`](../adr/02-F3-tinh-gia-la-ham-thuan.md)

## Điều học được (sau khi refactor)

- **Class giả ít nhất là không cần class giả.** S5 giúp thay database, F3 làm cho phần tính không cần database.
- **Trạng thái khó dựng thành con số.** "Còn đúng một lượt" chỉ là `new CouponFacts(coupon, 0, 4)` với mã 5 lượt. Trước đây
  phải tạo 4 đơn hàng giả, nên ca này chưa từng được test.
- **Test thứ tự báo lỗi trở nên rẻ.** Ba ca "lỗi nào báo trước" giờ mỗi ca một dòng.
- **Hàm thuần có giá.** Vỏ phải lấy hết dữ liệu trước, nên mã hết hạn tốn thêm 2 query.
- **`checkout` vẫn là vỏ, và như vậy là đúng.** Thu tiền, trừ kho, gửi email là mục đích của nó, không phải thứ cần giấu đi.

## Câu hỏi còn mở

- 5 trong 10 test của `PricingServiceTest` giờ trùng với test của lõi. Nên giữ, hay chỉ để lại test cho việc lấy dữ liệu?
- Lõi ném `RuntimeException` với mã lỗi là chuỗi. Trả về kết quả như một giá trị thì có hơn không? (F4)
- `Order` vẫn giữ 4 `Money` rời thay vì một `PriceBreakdown`.
