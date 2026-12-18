# P4. Composite

> **Nhóm:** Design pattern · **Thứ tự làm:** 12/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/12-P4-composite.md](../learning/12-P4-composite.md)  
> Trước: [F2. Mở rộng theo kiểu hay theo thao tác](11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md) · Sau: [P8. Specification](13-P8-specification.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** một nhóm object được dùng giống hệt một object.
- **Chỗ áp dụng:** phần áp mã trong `PriceCalculator`, và mọi nơi đang giả định "mỗi đơn một mã": lệnh, `PricingService`, `Order`, bảng `orders`.
- **Nỗi đau:** CR3. Bản thô phải sửa 16 chỗ, 5 luật áp mã thành 4 bản. Code hiện tại còn lờ đi trong im lặng khi nhập hai mã.
- **Composite như bản đầu của plan không đủ:** `CombinedDiscount` áp mọi mã liền một mạch, còn CR3 đòi kiểm tra đơn tối thiểu của mã ship trên tiền hàng đã trừ mã giảm tiền, tức là kiểm tra phải xen giữa hai lần giảm.
- **Việc làm:**
  1. Bài tập: viết `CombinedDiscount implements Discount` trong một file test, gồm cả một test cho thấy chỗ nó vướng với CR3.
  2. `PriceCalculator` nhận danh sách mã và lặp: kiểm tra luật, giảm, rồi tới mã kế. Không mã, một mã, hai mã đi chung một đường. Mọi lệnh cũ chạy y hệt, file golden không được đổi.
  3. `CouponCombination` giữ luật "tối đa một mã giảm tiền và một mã ship", từ chối bằng `COUPON_COMBINATION_NOT_ALLOWED`, và tự xếp mã giảm tiền lên trước. Mỗi `Discount` cho biết nó thuộc nhóm nào.
  4. Migration `V6`: bảng `order_coupons(order_id, coupon_code, discount)`, chép mã của các đơn cũ sang. Ba truy vấn đếm lượt và báo cáo chuyển sang đọc bảng này. `Order` giữ danh sách mã đã áp thay cho một `couponCode`.
  5. `cart show` và `checkout` nhận tối đa hai mã. Thêm 10 test của CR3.
- **Giữ lại:** cột `orders.coupon_code`, không đọc và không ghi nữa. Xóa cột là bước sau của expand / migrate / contract.
- **Không làm:** transaction cho `checkout`, dù CR3 thêm một bước ghi.
- **Không nên dùng khi:** không bao giờ có nhiều phần tử; hoặc giữa các phần tử cần làm thêm việc khác, như ở đây.
- **Xong khi:** phần tính giá không phân biệt đơn có một mã hay nhiều mã; 5 luật áp mã vẫn chỉ có một bản.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR3 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/12-P4-composite.md`](../learning/12-P4-composite.md)
