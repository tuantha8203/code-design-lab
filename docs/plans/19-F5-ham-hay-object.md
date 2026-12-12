# F5. Hàm hay object

> **Nhóm:** OOP và FP · **Thứ tự làm:** 19/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/19-F5-ham-hay-object.md](../learning/19-F5-ham-hay-object.md)  
> Trước: [P5. Decorator](18-P5-decorator.md) · Sau: [P10. State](20-P10-state.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** trong ngôn ngữ có lambda, nhiều pattern chỉ là một hàm. Higher-order function.
- **Chỗ áp dụng:** phí ship (sau P7), log và retry (sau P5).
- **Phương án OOP:** class `StandardShipping implements ShippingFeePolicy`, class `RetryingPaymentGateway`.
- **Phương án FP:** `Map<ShippingMethod, Function<Order, Money>>`; hàm `withRetry(3, gateway::charge)` trả về hàm đã bọc.
- **Bài tập so sánh:** thêm yêu cầu "phí ship nhanh khác nhau theo khu vực, đọc bảng phí từ file cấu hình" trên cả hai nhánh. Xem bên nào vẫn gọn.
- **Xong khi:** ADR trả lời được: khi nào một biến thể đáng thành class (có cấu hình, trạng thái, nhiều method, cần tên riêng), khi nào một hàm là đủ.
- **Tài liệu:** mục 5, mục 6.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Hoàn thành file learning [`docs/learning/19-F5-ham-hay-object.md`](../learning/19-F5-ham-hay-object.md)
- [ ] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F5
