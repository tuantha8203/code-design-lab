# F3. Hàm thuần: functional core, imperative shell

> **Nhóm:** OOP và FP · **Thứ tự làm:** 7/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/07-F3-ham-thuan-functional-core-imperative-shell.md](../learning/07-F3-ham-thuan-functional-core-imperative-shell.md)  
> Trước: [P2. Builder](06-P2-builder.md) · Sau: [F4. Exception hay Result](08-F4-exception-hay-result.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** hàm thuần (cùng đầu vào luôn cho cùng kết quả, không side effect); đẩy I/O ra rìa hệ thống.
- **Chỗ áp dụng:** tính giá đơn hàng.
- **Nỗi đau:** CR3, CR4.
- **Phương án OOP:** `PricingService` có field repository, đọc mã từ database ngay trong lúc tính.
- **Phương án FP:** hàm thuần `price(cart, discounts, shippingOption, now) → PriceBreakdown`. Các bước (tạm tính → giảm tiền → phí ship → tổng) là một danh sách hàm, chạy lần lượt bằng `reduce`. Lớp vỏ `CheckoutService` đọc database, gọi hàm thuần, rồi ghi kết quả.
- **Bài tập so sánh:** viết 20 unit test cho phần tính giá trên cả hai nhánh. Đếm số mock mỗi bên cần.
- **Xong khi:** hàm tính giá không có I/O và không tự đọc giờ hệ thống; 20 test chạy dưới 1 giây; có ADR.
- **Tài liệu:** mục 5, mục 7.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR3, CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/07-F3-ham-thuan-functional-core-imperative-shell.md`](../learning/07-F3-ham-thuan-functional-core-imperative-shell.md)
- [ ] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F3
