# P11. Observer

> **Nhóm:** Design pattern · **Thứ tự làm:** 22/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/22-P11-observer.md](../learning/22-P11-observer.md)  
> Trước: [F7. Mô hình hóa trạng thái bằng kiểu](21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md) · Sau: [P6. Facade](23-P6-facade.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** bên phát sự kiện không cần biết ai đang nghe.
- **Chỗ áp dụng:** cuối `checkout` và `cancelOrder`. Hai sự kiện: `sealed interface OrderEvent permits OrderPlaced, OrderCancelled`.
- **Nỗi đau:** CR6. Bản thô thêm thẳng SMS và điểm thưởng vào `checkout`: 2 tham số constructor, 2 khối `try / catch` giống nhau, thêm kênh thứ tư tốn 6 chỗ. Code hiện tại còn một rủi ro sẵn có: gửi email ném lỗi thì khách thấy `ERROR` dù tiền đã trừ, rồi đặt lại.
- **Việc làm:**
  1. `OrderEventListener` và `OrderEvents` (giữ danh sách người nghe, gọi lần lượt, đồng bộ). `checkout` và `cancelOrder` phát sự kiện thay cho gọi `Notifier`. Một class `NotificationListener` bọc một `Notifier`, dùng cho mọi kênh; không cần `EmailListener` và `SmsListener` riêng.
  2. Người nghe bị lỗi thì `OrderEvents` bắt lại, ghi log mức `ERROR` kèm mã đơn, rồi gọi người kế tiếp. Đơn vẫn thành công.
  3. Điểm thưởng: cột `customers.points` (migration `V10`, bảng đã có từ CR11), `LoyaltyPointsListener`, lệnh `points show`.
  4. SMS: gửi, lệnh `sms set ok|fail` và `sms set down <n>`, log và thử lại tối đa 3 lần. `Notifier` trả về đã gửi được hay chưa, và hàm thử lại được viết tổng quát vì đây là kiểu kết quả thứ hai (ADR 05).
- **Làm bù:** trừ điểm và báo SMS khi hủy đơn (CR7), log và thử lại SMS (CR8).
- **Cộng điểm bị lỗi:** đơn vẫn `OK`, lỗi ghi log để người vận hành cộng bù. Bản thô để lỗi bay ra, nhưng như vậy khách tưởng đơn hỏng và đặt lại.
- **Không đưa thành người nghe:** trừ tiền, lưu đơn, trừ kho, xóa giỏ. Chúng là kết quả của việc đặt hàng, hỏng thì không được im lặng.
- **`switch` trên `OrderEvent` không có `default`,** nên người nghe nào cũng phải trả lời cả khi đặt lẫn khi hủy. Đây là lời giải một phần cho chỗ còn hở của P10: thêm việc vào `checkout` mà quên sửa `cancelOrder`.
- **Không nên dùng khi:** chỉ có một bên nghe và thứ tự chạy quan trọng; gọi thẳng sẽ rõ hơn.
- **Xong khi:** thêm một việc phụ mới không sửa `OrderService`; test checkout không gửi email thật; một người nghe bị lỗi không làm hỏng đơn và không chặn người nghe khác.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR6 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/22-P11-observer.md`](../learning/22-P11-observer.md)
