# P13. Command (tùy chọn)

> **Nhóm:** Design pattern · **Thứ tự làm:** 26/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/26-P13-command-tuy-chon.md](../learning/26-P13-command-tuy-chon.md)  
> Trước: [F6. Biến đổi dữ liệu bằng map/filter/reduce](25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md) · Sau: [Z1. Gỡ phần thừa](27-Z1-go-phan-thua.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** đóng gói một thao tác thành object để lưu, xếp hàng, hoặc hoàn tác.
- **Chỗ áp dụng:**
  - Lịch sử đổi giá của admin: `price undo`, `price redo`.
  - Chuỗi `if` trong `ShopController.dispatch` và constructor 13 tham số: mỗi nhóm lệnh thành một object, tra theo từ đầu tiên.
- **Nỗi đau:** CR13. Không lưu được "vừa làm gì" để đảo ngược; thêm lệnh phải sửa chuỗi `if` và constructor (Switch Statements, Large
  Class, Long Parameter List).
- **Việc làm:**
  1. File so sánh trong test: một `record` giữ giá trước và giá sau, và `interface Command` có `execute()`, `undo()`. Thử thêm yêu cầu
     "undo cả `product limit`" cho mỗi cách. Chọn một.
  2. Dọn đường, không đổi hành vi: tách `ShopController` thành các nhóm lệnh. Golden không đổi.
  3. CR13: 15 test của bản thô chạy đỏ trước, rồi thêm `price set`, `price discount`, `price undo`, `price redo`.
  4. Làm bù CR10: `report export json` có key `"shippingMethod"` ngay sau `"shipping"`. Phần này bị sót ở P12.
- **Quyết định:**
  - Sau khi so sánh: lịch sử là các `record` giữ hai hàm (`UndoHistory.Step`), không có `interface Command`. Lý do ở file learning.
  - Lưu giá cũ, không tính ngược: phép giảm đã làm tròn. Chỉ lưu giá, không lưu cả sản phẩm, để undo không kéo tồn kho về theo.
  - Cả lô ghi trong một transaction; ghi xong mới đổi lịch sử, để ghi lỗi thì lịch sử giữ nguyên.
  - `price discount 10` mà không có SKU nào thì báo lỗi như các lệnh thiếu tham số, không ghi bước rỗng vào lịch sử.
  - Giảm giá theo danh sách SKU hoặc `all`. `docs/spec.md` ghi "theo danh mục", nhưng sản phẩm chưa có danh mục.
- **Không nên dùng khi:** thao tác không cần hoàn tác, xếp hàng hay ghi lại. Với undo, chỉ có một loại thao tác thì giữ dữ liệu trước và
  sau là đủ.
- **Xong khi:** hoàn tác được các lần đổi giá gần nhất; thêm một nhóm lệnh không phải sửa `ShopController`.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR13 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/26-P13-command-tuy-chon.md`](../learning/26-P13-command-tuy-chon.md)
