# P8. Specification

> **Nhóm:** Design pattern · **Thứ tự làm:** 13/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/13-P8-specification.md](../learning/13-P8-specification.md)  
> Trước: [P4. Composite](12-P4-composite.md) · Sau: [P9. Chain of Responsibility](14-P9-chain-of-responsibility.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** mỗi điều kiện nghiệp vụ là một object, ghép được bằng `and`, `or`, `not`.
- **Chỗ áp dụng:** bốn luật trong `PriceCalculator.checkUsable`: hạn dùng, đơn tối thiểu, mỗi khách một lần, còn lượt.
- **Nỗi đau:** CR3. Bản thô chép các luật này thành 4 bản. Plan S1 và F3 đã gom về một bản, nên phần còn lại chỉ là: hàm gặp lỗi thì `throw` ngay, nên chỉ cho biết lỗi đầu tiên và không dùng lẻ được từng luật.
- **Việc làm:**
  1. Trong một file test, viết `CouponRule` với `violations(context) → List<ErrorCode>` và `and`, cùng bốn luật hiện có. So với `checkUsable`: lỗi đầu tiên phải giống nhau trên mọi tổ hợp vi phạm.
  2. Viết các chức năng cần dùng luật theo cách khác: liệt kê mọi lý do không thỏa, ghép một phần các luật, và "mã nào áp được cho giỏ này". Xem cái nào `checkUsable` không làm được.
  3. Thử thêm một luật thứ năm theo cả hai cách, đếm số chỗ phải sửa.
  4. Quyết định có đưa vào code thật không, ghi lý do vào learning.
- **Không làm `or` và `not`:** chưa luật nào cần, và chúng không có câu trả lời rõ ràng cho "báo lỗi gì".
- **Không thêm lệnh mới:** chưa CR nào yêu cầu các chức năng ở bước 2.
- **Không nên dùng khi:** chỉ có vài điều kiện cố định, luôn chạy cùng nhau, và chỉ cần lỗi đầu tiên.
- **Xong khi:** trong bản so sánh, thêm điều kiện mới chỉ là thêm một luật; có quyết định kèm lý do, và nêu rõ khi nào nên xem lại.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/13-P8-specification.md`](../learning/13-P8-specification.md)
