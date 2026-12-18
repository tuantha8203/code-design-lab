# F3. Hàm thuần: functional core, imperative shell

> **Nhóm:** OOP và FP · **Thứ tự làm:** 7/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/07-F3-ham-thuan-functional-core-imperative-shell.md](../learning/07-F3-ham-thuan-functional-core-imperative-shell.md)  
> Trước: [P2. Builder](06-P2-builder.md) · Sau: [F4. Exception hay Result](08-F4-exception-hay-result.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** hàm thuần (cùng đầu vào luôn cho cùng kết quả, không side effect); đẩy I/O ra rìa hệ thống.
- **Chỗ áp dụng:** `PricingService`.
- **Nỗi đau:** CR4. `PricingService` trộn việc lấy dữ liệu (đọc mã, đếm lượt, xem ngày) với việc suy nghĩ trên dữ liệu đó (kiểm tra luật, tính tiền). Muốn test một phép tính phải dựng 2 class giả và một đồng hồ đứng yên; muốn nói "mã đã được dùng" phải tạo một đơn hàng giả.
- **Phương án OOP (code hiện tại):** `PricingService` có field repository và `Clock`, đọc dữ liệu ngay trong lúc tính.
- **Phương án FP:**
    - Lõi: class `PriceCalculator` chỉ có hàm thuần `price(lines, couponFacts, today) → PriceBreakdown`. Không repository, không `Clock`, không I/O.
    - `CouponFacts` là `record` gom những gì cần biết về mã: `coupon`, số lượt khách này đã dùng, tổng số lượt đã dùng.
    - Vỏ: `PricingService` đọc mã (báo `COUPON_NOT_FOUND` nếu không có), đếm lượt, xem ngày, rồi gọi lõi. `cart show` và `checkout` không phải sửa.
    - Thứ tự lỗi giữ nguyên: `EXPIRED` → `MIN_ORDER_NOT_MET` → `ALREADY_USED` → `USAGE_LIMIT_REACHED`. File golden không được đổi.
- **Không làm:**
    - Tham số `shippingOption`: chưa có tính năng chọn cách giao, đó là việc của CR10.
    - Chạy các bước bằng danh sách hàm và `reduce`: chỉ có 4 bước cố định, viết thẳng ra dễ đọc hơn.
    - Làm lại CR3 (áp hai mã): cần mã `FREESHIP` của CR1. Để cho plan [P4. Composite](12-P4-composite.md).
- **Bài tập so sánh:** viết 20 unit test cho phần tính giá bằng phương án FP, so với các test đang có của phương án OOP. Đếm số class giả và số dòng chuẩn bị mỗi bên cần.
- **Cái giá cần đo:** vỏ phải lấy hết dữ liệu trước khi biết có cần không. Mã hết hạn vẫn bị đếm lượt, tốn thêm 2 query.
- **Xong khi:** `PriceCalculator` không import `repository`, không nhận `Clock` và không gọi `LocalDate.now`; 20 test của nó chạy dưới 1 giây và không dùng class giả nào; có ADR.
- **Tài liệu:** mục 5, mục 7.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/07-F3-ham-thuan-functional-core-imperative-shell.md`](../learning/07-F3-ham-thuan-functional-core-imperative-shell.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F3
