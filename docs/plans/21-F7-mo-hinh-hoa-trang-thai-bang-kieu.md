# F7. Mô hình hóa trạng thái bằng kiểu

> **Nhóm:** OOP và FP · **Thứ tự làm:** 21/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md](../learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)  
> Trước: [P10. State](20-P10-state.md) · Sau: [P11. Observer](22-P11-observer.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** "make illegal states unrepresentable": để compiler chặn trạng thái sai thay vì kiểm tra lúc chạy.
- **Chỗ áp dụng:** vòng đời đơn hàng (sau P10).
- **Nỗi đau:** P10 chặn bước chuyển sai lúc chạy, chưa phải lúc biên dịch; và 4 trạng thái với 3 bước chuyển đang tốn 6 file.
- **Ba phương án:**
  - A, OOP: State pattern ở P10, mỗi trạng thái một class.
  - B, ở giữa: `enum` cùng một bảng chuyển trạng thái.
  - C, FP: `sealed interface Order permits PaidOrder, ShippingOrder, CompletedOrder, CancelledOrder`, hàm `ship(PaidOrder) → ShippingOrder`. Gọi `ship` với một `CancelledOrder` thì không biên dịch được. Không có `NewOrder`, vì đơn chỉ được tạo sau khi đã trả tiền.
- **Giới hạn của phương án C:** đơn đọc từ database lên thì compiler không biết đang ở trạng thái nào, nên vẫn phải kiểm tra lúc chạy một lần ở cửa vào.
- **Bài tập so sánh:** trong một file test, với class rút gọn (thay cho các nhánh git, như F2, F4, F5): thêm trạng thái "Đang hoàn tiền" (`PAID → REFUNDING → CANCELLED`) trên cả ba cách. Đếm chỗ phải sửa, và ghi lại cách nào để compiler bắt được chỗ quên xử lý.
- **Trạng thái này có ích thật:** đổi sang `REFUNDING` trước khi hoàn tiền thì chương trình chết giữa chừng vẫn để lại dấu vết, giải được chỗ còn hở của P10. Plan này chỉ làm trong file so sánh, chưa thêm vào code thật.
- **Xong khi:** có ADR so sánh ba cách và trả lời được khi nào dùng cách nào. (Chuỗi trạng thái kiểu `String` đã bỏ ở P10.)
- **Tài liệu:** mục 5.4, 5.5, 10.5.4.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md`](../learning/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F7
