# F2. Mở rộng theo kiểu hay theo thao tác

> **Nhóm:** OOP và FP · **Thứ tự làm:** 11/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md](../learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)  
> Trước: [P1. Factory](10-P1-factory.md) · Sau: [P4. Composite](12-P4-composite.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** Expression Problem. Class hierarchy làm rẻ việc thêm *kiểu* mới; sealed type kèm pattern matching làm rẻ việc thêm *thao tác* mới.
- **Chỗ áp dụng:** các loại mã giảm giá (sau S2 và P1).
- **Phương án OOP (code hiện tại):** `interface Discount`, mỗi loại một class chứa mọi thao tác của nó.
- **Phương án FP:** `sealed interface Discount`, mỗi loại là một `record` chỉ chứa dữ liệu. Các hàm `apply(discount, before, lines)` và `describe(discount)` dùng `switch` không có `default`, để compiler kiểm tra đủ trường hợp.
- **Bài tập so sánh:** viết cả hai phương án trong một file test, không tách nhánh git. Trên mỗi phương án:
    - (a) thêm một loại mã: giảm một số tiền cho mỗi sản phẩm trong giỏ;
    - (b) thêm một thao tác: `describe`, sinh mô tả cho khách.

  Ghi số chỗ phải sửa trong code cũ thành bảng 2 × 2, và thử xem compiler có nhắc khi làm thiếu không.
- **Đổi so với bản đầu của plan:**
    - Loại "giảm theo hạng thành viên" cần khái niệm thành viên, shop chưa có. Thay bằng loại đơn giản hơn ở (a).
    - Thao tác "kiểm tra cấu hình hợp lệ" đã nằm trong constructor của từng loại.
- **Không làm:** đưa `describe` hay loại mã ở (a) vào code thật, vì chưa có CR nào yêu cầu. Code thật chỉ đổi nếu chọn FP.
- **Bẫy:** nhánh `default` trong `switch` trên kiểu `sealed` làm compiler hết nhắc khi có loại mới.
- **Xong khi:** có bảng 2 × 2 và ADR chọn một phương án cho code-design-lab.
- **Tài liệu:** mục 5.4, 5.5.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md`](../learning/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F2
