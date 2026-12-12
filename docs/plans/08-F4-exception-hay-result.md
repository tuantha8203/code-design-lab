# F4. Exception hay Result

> **Nhóm:** OOP và FP · **Thứ tự làm:** 8/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/08-F4-exception-hay-result.md](../learning/08-F4-exception-hay-result.md)  
> Trước: [F3. Hàm thuần: functional core, imperative shell](07-F3-ham-thuan-functional-core-imperative-shell.md) · Sau: [S2. Open/Closed](09-S2-open-closed.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** lỗi nghiệp vụ dự kiến được và lỗi hạ tầng; exception và `Result`/`Either`.
- **Chỗ áp dụng:** áp mã (hết hạn, đơn chưa đủ tối thiểu), checkout (hết hàng, thanh toán bị từ chối), database lỗi.
- **Nỗi đau:** `null`, `-1` và `Exception` chung từ giai đoạn 1; hai cổng thanh toán báo lỗi theo hai kiểu khác nhau (CR5).
- **Phương án OOP:** exception có kiểu riêng, như `CouponExpiredException`.
- **Phương án FP:** `sealed interface Result<T, E>` gồm `Ok` và `Err`; lỗi nghiệp vụ là `sealed interface CheckoutError`.
- **Bài tập so sánh:** cài `applyCoupon` theo cả hai cách. Đếm số chỗ người gọi có thể quên xử lý lỗi mà compiler không báo.
- **Xong khi:** không còn hàm trả `null` hay `-1`; mọi lỗi nghiệp vụ có kiểu riêng; ADR ghi quy tắc: lỗi nào dùng cách nào.
- **Tài liệu:** mục 4.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR5 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/08-F4-exception-hay-result.md`](../learning/08-F4-exception-hay-result.md)
- [ ] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F4
