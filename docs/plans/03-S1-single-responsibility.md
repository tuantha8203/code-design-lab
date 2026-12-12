# S1. Single Responsibility

> **Nhóm:** SOLID · **Thứ tự làm:** 3/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/03-S1-single-responsibility.md](../learning/03-S1-single-responsibility.md)  
> Trước: [F1. Bất biến và value object](02-F1-bat-bien-va-value-object.md) · Sau: [S5. Dependency Inversion](04-S5-dependency-inversion.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** một module chỉ có một lý do để thay đổi, tức là chỉ chịu trách nhiệm trước một nhóm người. "Trách nhiệm" là một mảng kiến thức, không phải một bước xử lý.
- **Chỗ áp dụng:** `ShopService`.
- **Nỗi đau:** CR2. Công thức tiền giảm nằm ở 3 nơi, báo cáo lệch với số khách trả.
- **Việc làm:**
  1. Liệt kê các method của `ShopService`. Ghi cạnh mỗi method nhóm người sẽ yêu cầu sửa nó: khuyến mãi, kho, thanh toán, kế toán.
  2. Tách theo nhóm thành `CartService`, `PricingService`, `PaymentService`, `ReportService`.
  3. Đưa công thức tiền giảm về một chỗ; báo cáo gọi chỗ đó thay vì tự tính bằng SQL.
- **Bẫy:** tách mỗi bước một class nông như `Validator`, `Calculator`, `Saver` (temporal decomposition).
- **Xong khi:** mỗi class mới chỉ có một nhóm người yêu cầu sửa; công thức tiền giảm chỉ còn một chỗ; làm lại CR2 chỉ sửa 1 file.
- **Tài liệu:** mục 2.3.1, 3.4.3, 5.2.3.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR2 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/03-S1-single-responsibility.md`](../learning/03-S1-single-responsibility.md)
