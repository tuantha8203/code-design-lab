# P10. State

> **Nhóm:** Design pattern · **Thứ tự làm:** 20/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/20-P10-state.md](../learning/20-P10-state.md)  
> Trước: [F5. Hàm hay object](19-F5-ham-hay-object.md) · Sau: [F7. Mô hình hóa trạng thái bằng kiểu](21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** hành vi phụ thuộc trạng thái được đặt vào object trạng thái.
- **Chỗ áp dụng:** trạng thái của `Order`, hiện là `String`. Bốn trạng thái: `Paid`, `Shipping`, `Completed`, `Cancelled`; mỗi class tự trả lời `ship()`, `complete()`, `cancel()`. Không có `NewState` và `pay()`, vì đơn chỉ được tạo sau khi đã trả tiền.
- **Nỗi đau:** CR7. `shipOrder` và `completeOrder` ghi đè trạng thái mà không kiểm tra: giao đơn hai lần, hoàn tất đơn chưa giao đều được. Bản thô chép cùng một kiểu `if` vào 3 hàm.
- **Luật chuyển trạng thái:** `PAID → SHIPPING → COMPLETED`, `PAID → CANCELLED`. Mọi chuyển khác báo `INVALID_STATUS`.
- **Việc làm:**
  1. `Order.state` kiểu `OrderState` thay cho `String status`; một chỗ duy nhất đổi tên trong database thành object. Chưa kiểm tra gì, không đổi hành vi.
  2. `ship()` và `complete()` trong từng trạng thái, mặc định là từ chối. File golden đổi có chủ ý: hoàn tất đơn 3 khi chưa giao giờ báo `INVALID_STATUS`.
  3. Dọn đường cho hoàn tiền: đơn nhớ cổng đã thu tiền (migration `V9`); interface `Refundable` riêng (ý của S3), `FakePayGateway` cài, `QuickPayAdapter` thì không; tách vòng lặp thành hàm `retry` (ADR 05) dùng cho cả thu và hoàn tiền; bọc log và thử lại cho `Refundable`.
  4. Làm CR7: lệnh `order cancel`, hoàn tiền, cộng lại kho, trả lại mã, email báo hủy, báo cáo bỏ qua đơn đã hủy.
- **Trạng thái chỉ trả lời "có được không, sang đâu".** Hoàn tiền, cộng kho, gửi email là việc của `OrderService`, vì chúng cần repository và cổng thanh toán.
- **Thứ tự khi hủy:** hỏi trạng thái → hoàn tiền → đổi trạng thái → cộng kho → gửi email. Mã hoàn tiền cố định theo đơn, để gọi lại thì cổng nhận ra.
- **Đơn 0đ** không gọi cổng khi hoàn, kể cả khi cổng không hoàn tiền được.
- **Thêm so với CR7:** đơn đã hủy không tính là đơn đầu tiên trong luật `FIRST_ORDER_LIMIT` (CR11), để khách không đặt một đơn nhỏ rồi hủy nhằm lách giới hạn.
- **Chưa làm:** điểm thưởng và SMS khi hủy (chưa có CR6); transaction.
- **So với Strategy:** Strategy do bên ngoài chọn và đứng yên; State tự chuyển sang trạng thái kế tiếp. Sau plan này làm F7 trên cùng chỗ code.
- **Không nên dùng khi:** chỉ 2–3 trạng thái và ít hành vi; `enum` là đủ.
- **Xong khi:** không còn so sánh chuỗi trạng thái trong code Java ngoài chỗ đổi tên thành object. Câu SQL của báo cáo vẫn lọc theo tên.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR7 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/20-P10-state.md`](../learning/20-P10-state.md)
