# S1. Single Responsibility

> **Nhóm:** SOLID · **Thứ tự làm:** 3/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/03-S1-single-responsibility.md](../learning/03-S1-single-responsibility.md)  
> Trước: [F1. Bất biến và value object](02-F1-bat-bien-va-value-object.md) · Sau: [S5. Dependency Inversion](04-S5-dependency-inversion.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** một module chỉ có một lý do để thay đổi, tức là chỉ chịu trách nhiệm trước một nhóm người. "Trách nhiệm" là một mảng kiến thức, không phải một bước xử lý.
- **Chỗ áp dụng:** `CartService.showCart` và `OrderService.checkout`.
- **Nỗi đau:** CR2 (mục 2 và 3 của [NOTES.md](../../NOTES.md)).
    - Luật áp mã, công thức tiền giảm và phí ship `30000` chép ở 2 nơi. Hai bản đã lệch nhau: `cart show` không kiểm tra `COUPON_ALREADY_USED` và `COUPON_USAGE_LIMIT_REACHED`, nên khách thấy được giảm ở giỏ nhưng bị từ chối lúc thanh toán.
    - `checkout` chứa luật của nhiều nhóm người: khuyến mãi, giao hàng, kho, thanh toán, chăm sóc khách hàng. Đổi luật mã phải mở đúng hàm đang thu tiền và trừ kho.
    - Báo cáo không bị lệch: nó cộng tiền giảm đã lưu trong đơn, không tự tính lại.
- **Việc làm:**
  1. Liệt kê các method của `CartService` và `OrderService`, tách `checkout` thành từng đoạn. Ghi cạnh mỗi mục nhóm người sẽ yêu cầu sửa nó.
  2. Tạo `PricingService`: nhận các dòng hàng (kèm giá) và mã, trả về `PriceBreakdown`. Chuyển vào đó phần tính tạm tính, công thức tiền giảm, phí ship và 3 luật mã mà hai nơi đang giống nhau. `showCart` và `checkout` cùng gọi nó. Hai luật về lượt dùng tạm để lại trong `checkout`. Bước này chỉ đổi cấu trúc: file golden không được đổi.
  3. Làm lại CR2: chuyển hai luật về lượt dùng vào `PricingService`. Bước này đổi hành vi của `cart show` có chủ đích: thêm 4 test của CR2, cập nhật file golden và đọc diff.
  4. Giữ nguyên thứ tự lỗi của `checkout`: `OUT_OF_STOCK` báo trước các lỗi về mã.
- **Đã có sẵn, không cần tách:** `CartService`, `PaymentService`, `ReportService`.
- **Bẫy:** tách mỗi bước một class nông như `Validator`, `Calculator`, `Saver` (temporal decomposition).
- **Xong khi:** `PricingService` chỉ có một nhóm người yêu cầu sửa; luật áp mã và công thức tiền giảm chỉ còn một chỗ; `cart show` và `checkout` cho cùng kết quả về mã; từ đó về sau, đổi một luật mã chỉ sửa 1 file code.
- **Tài liệu:** mục 2.3.1, 3.4.3, 5.2.3.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR2 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/03-S1-single-responsibility.md`](../learning/03-S1-single-responsibility.md)
