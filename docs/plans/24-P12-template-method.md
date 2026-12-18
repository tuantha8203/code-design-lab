# P12. Template Method

> **Nhóm:** Design pattern · **Thứ tự làm:** 24/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/24-P12-template-method.md](../learning/24-P12-template-method.md)  
> Trước: [P6. Facade](23-P6-facade.md) · Sau: [F6. Biến đổi dữ liệu bằng map/filter/reduce](25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** lớp cha cố định khung các bước, lớp con điền những bước khác nhau.
- **Chỗ áp dụng:** xuất đơn hàng ra CSV và JSON. Hiện chỉ có `ReportService.exportCsv`.
- **Nỗi đau:** CR9. Bản thô chép khung duyệt đơn của `exportCsv` sang `exportJson`. Phần lấy dữ liệu thì không còn bị lặp: `Order` đã
  mang sẵn mã và dòng hàng, đã sắp thứ tự, và `Json.quote` có từ P6.
- **Việc làm:**
  1. Viết file so sánh trong test, ba cách cho cùng một kết quả: Template Method (kế thừa), composition (class giữ khung nhận một object
     định dạng), và `interface` một hàm dùng `Collectors.joining`. Chọn một.
  2. Dọn đường, không đổi hành vi: tách `ExportService` khỏi `ReportService`, vì báo cáo bỏ đơn đã hủy còn xuất dữ liệu thì giữ. CSV giữ
     nguyên từng ký tự.
  3. CR9: 7 test của bản thô chạy đỏ trước, rồi thêm `report export json`, cột `status` và escape CSV.
- **Quyết định:**
  - Sau khi so sánh: chọn `interface` một hàm (`OrderExporter`), không dùng Template Method. Lý do ở file learning.
  - File golden đổi ở bước 3, và chỉ ở phần CSV, vì CR9 thêm cột `status` vào cuối.
  - CSV escape cả ký tự xuống dòng. CR9 chỉ nói tới `,` và `"`, nhưng qua REST thì tên khách có thể chứa xuống dòng.
  - `report export <định dạng lạ>` vẫn trả `ERROR UNKNOWN_COMMAND`.
  - Không sửa số câu truy vấn của `findAll` (1 + 2N cho N đơn), vì không liên quan tới pattern này. Ghi vào phần để ngỏ.
- **Bẫy cần kiểm tra khi so sánh:** khi chưa có đơn nào, CSV chỉ in header, không có xuống dòng ở cuối. Header của CSV là một dòng như
  mọi dòng khác, còn `[` của JSON thì không, nên khung `header → rows → footer` có thể không phải là khung chung thật.
- **Không nên dùng khi:** các định dạng không thật sự có chung khung, hoặc khung nhỏ tới mức một lời gọi thư viện đã đủ.
- **Xong khi:** thêm một định dạng mới chỉ thêm một class và một dòng đăng ký trong `Main`; có ghi chú so sánh với cách composition.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR9 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/24-P12-template-method.md`](../learning/24-P12-template-method.md)
