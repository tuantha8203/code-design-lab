# F2. Mở rộng theo kiểu hay theo thao tác

> **Nhóm:** OOP và FP · **Thứ tự làm:** 11/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md](../learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)  
> Trước: [P1. Factory](10-P1-factory.md) · Sau: [P4. Composite](12-P4-composite.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** Expression Problem. Class hierarchy làm rẻ việc thêm *kiểu* mới; sealed type kèm pattern matching làm rẻ việc thêm *thao tác* mới.
- **Chỗ áp dụng:** các loại mã giảm giá (sau S2 và P1).
- **Phương án OOP:** giữ `interface Discount` với mỗi loại một class, như ở S2.
- **Phương án FP:** `sealed interface Discount permits Percent, Fixed, FreeShip, BuyXGetY`, mỗi loại là một `record` chỉ chứa dữ liệu. Các hàm `apply(discount, order)`, `describe(discount)` dùng `switch` mà compiler kiểm tra đủ trường hợp.
- **Bài tập so sánh:** trên cả hai nhánh, (a) thêm loại mã "giảm theo hạng thành viên", (b) thêm thao tác "sinh mô tả hiển thị" và "kiểm tra cấu hình mã hợp lệ". Ghi số file phải sửa thành bảng 2 × 2.
- **Xong khi:** có bảng 2 × 2 và ADR chọn một phương án cho code-design-lab.
- **Tài liệu:** mục 5.4, 5.5.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Hoàn thành file learning [`docs/learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md`](../learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)
- [ ] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F2
