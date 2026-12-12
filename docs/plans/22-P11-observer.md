# P11. Observer

> **Nhóm:** Design pattern · **Thứ tự làm:** 22/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/22-P11-observer.md](../learning/22-P11-observer.md)  
> Trước: [F7. Mô hình hóa trạng thái bằng kiểu](21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md) · Sau: [P6. Facade](23-P6-facade.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** bên phát sự kiện không cần biết ai đang nghe.
- **Chỗ áp dụng:** sự kiện `OrderPlaced`; các listener `EmailListener`, `SmsListener`, `LoyaltyPointsListener`.
- **Nỗi đau:** CR6.
- **Việc làm:** event bus đồng bộ, chạy trong cùng tiến trình. Quyết định và ghi lại: lỗi ở một listener có làm hỏng đơn hàng không (gợi ý: không; bắt lỗi và ghi log).
- **Không nên dùng khi:** chỉ có một bên nghe và thứ tự chạy quan trọng; gọi thẳng sẽ rõ hơn.
- **Xong khi:** thêm một việc phụ mới không sửa checkout; test checkout không gửi email thật.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR6 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/22-P11-observer.md`](../learning/22-P11-observer.md)
