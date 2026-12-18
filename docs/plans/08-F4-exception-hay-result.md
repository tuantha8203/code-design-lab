# F4. Exception hay Result

> **Nhóm:** OOP và FP · **Thứ tự làm:** 8/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/08-F4-exception-hay-result.md](../learning/08-F4-exception-hay-result.md)  
> Trước: [F3. Hàm thuần: functional core, imperative shell](07-F3-ham-thuan-functional-core-imperative-shell.md) · Sau: [S2. Open/Closed](09-S2-open-closed.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** lỗi nghiệp vụ dự kiến được và lỗi hạ tầng; exception và `Result`/`Either`.
- **Chỗ áp dụng:** luật mã (`PriceCalculator`, `PricingService`), `CartService`, `OrderService`, các khối `catch` trong `ShopController`, và `SQLException` trong `infra`.
- **Nỗi đau** (mục 1 và 6 của [NOTES.md](../../NOTES.md)):
    - Lỗi nghiệp vụ và lỗi hạ tầng đều là `RuntimeException`, nên controller bắt chung. Lỗi database bị in ra cho khách như một lỗi nghiệp vụ: `ERROR org.postgresql...`.
    - Mã lỗi là chuỗi gõ tay, gõ sai vẫn biên dịch được.
    - Nhìn chữ ký hàm không biết nó có thể lỗi gì.
    - `findBySku`, `findByCode`, `findById` trả `null` khi không tìm thấy. Quên kiểm tra là `NullPointerException`.
- **Phương án OOP:** exception có kiểu riêng cho lỗi nghiệp vụ, chung một cha `ShopException`.
- **Phương án FP:** `sealed interface Result<T, E>` gồm `Ok` và `Err`; lỗi nghiệp vụ là một kiểu đóng, `switch` thiếu ca là không biên dịch được.
- **Việc làm:**
  1. Bài tập so sánh: cài phần kiểm tra luật mã theo cả hai cách trong một file test. Đếm số chỗ người gọi có thể quên xử lý lỗi mà compiler không báo, và số chỗ phải chuyển tiếp lỗi bằng tay.
  2. Chọn cách cho lỗi nghiệp vụ, áp vào code thật. Chuỗi kết quả của mọi lệnh giữ nguyên, file golden không được đổi.
  3. Ba method `find...` trả `Optional` thay cho `null`.
  4. `infra` bọc `SQLException` thành `RepositoryException` (đặt trong package `repository`, để controller không phải biết `infra`). Đây là thay đổi hành vi có chủ đích: khách thấy `ERROR INTERNAL_ERROR`, chi tiết ghi ra log. Thêm test và ghi vào hợp đồng lệnh.
- **Giữ nguyên:** `IllegalArgumentException` trong constructor của `Money`, `Quantity`, `CouponCode`, `Coupon`. Đó là lỗi lập trình, trừ khi dữ liệu do người dùng gõ; controller đã dịch các ca đó.
- **Không làm:**
    - Làm lại CR5 (cổng `QuickPay`): cần interface cổng thanh toán của plan [P3. Adapter](16-P3-adapter.md).
    - Mã lỗi riêng cho lệnh thiếu hoặc sai tham số (`order show abc`): là việc phân tích lệnh, không phải lỗi nghiệp vụ. Hiện ra `INTERNAL_ERROR` nhờ `catch` cuối cùng ở `handle`.
- **Xong khi:** ba method `find...` không còn trả `null`; không còn `throw new RuntimeException("...")` với mã lỗi là chuỗi; lỗi database không lộ ra cho khách; ADR ghi quy tắc lỗi nào dùng cách nào.
- **Tài liệu:** mục 4.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/08-F4-exception-hay-result.md`](../learning/08-F4-exception-hay-result.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F4
