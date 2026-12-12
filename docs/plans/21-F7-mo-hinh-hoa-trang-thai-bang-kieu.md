# F7. Mô hình hóa trạng thái bằng kiểu

> **Nhóm:** OOP và FP · **Thứ tự làm:** 21/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md](../learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)  
> Trước: [P10. State](20-P10-state.md) · Sau: [P11. Observer](22-P11-observer.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** "make illegal states unrepresentable": để compiler chặn trạng thái sai thay vì kiểm tra lúc chạy.
- **Chỗ áp dụng:** vòng đời đơn hàng (sau P10).
- **Phương án OOP:** State pattern ở P10. Thêm phương án trung gian: `enum` cùng một bảng chuyển trạng thái.
- **Phương án FP:** `sealed interface Order permits NewOrder, PaidOrder, ShippedOrder, CompletedOrder, CancelledOrder`. Hàm `ship(PaidOrder) → ShippedOrder`, nên gọi `ship` với một `NewOrder` sẽ không biên dịch được.
- **Bài tập so sánh:** thêm trạng thái "Đang hoàn tiền" trên cả ba cách. Đếm file phải sửa, và ghi lại cách nào để compiler bắt được chỗ quên xử lý.
- **Xong khi:** không còn chuỗi trạng thái kiểu `String`; có ADR so sánh ba cách.
- **Tài liệu:** mục 5.4, 5.5, 10.5.4.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Hoàn thành file learning [`docs/learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md`](../learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)
- [ ] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F7
