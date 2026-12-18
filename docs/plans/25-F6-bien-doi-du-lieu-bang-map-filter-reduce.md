# F6. Biến đổi dữ liệu bằng map/filter/reduce

> **Nhóm:** OOP và FP · **Thứ tự làm:** 25/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md](../learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)  
> Trước: [P12. Template Method](24-P12-template-method.md) · Sau: [P13. Command (tùy chọn)](26-P13-command-tuy-chon.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** xử lý tập dữ liệu như chuỗi phép biến đổi trên dữ liệu bất biến, thay cho vòng lặp với biến cộng dồn.
- **Chỗ áp dụng:** `ReportService`: doanh thu theo ngày, top sản phẩm, tổng tiền giảm theo mã.
- **Nỗi đau:** đã ghi trong `NOTES.md`: `long[]` và `List<String[]>` bắt người đọc nhớ vị trí nào là gì; hai vòng lặp `StringBuilder`
  chỉ để nối dòng. Vòng lặp `HashMap` cộng dồn thì không có trong repo: cả ba báo cáo đã tính bằng SQL. CR2 cũng không liên quan, báo
  cáo không tự tính lại tiền giảm mà đọc từ `order_coupons`.
- **Phương án vòng lặp:** `for` cùng `HashMap`, sắp xếp rồi cắt.
- **Phương án FP:** `stream()` với `filter`, `flatMap`, `groupingBy`, `sorted`, `limit`.
- **Bài tập so sánh:** viết "top 5 sản phẩm" theo cả hai cách trong một file test, từ danh sách đơn. So số dòng và số chỗ có thể sai.
  Tìm một chỗ mà vòng lặp lại dễ đọc hơn stream.
- **Việc làm trong code thật, không đổi hành vi:**
  1. Ba `record` trong `model` thay cho `long[]` và `String[]`: `Revenue`, `ProductSales`, `CouponReport`
     (tên `CouponUsage` đã là một interface trong `repository`).
  2. Phần in báo cáo dùng `map` và `joining`.
- **Quyết định:** giữ SQL để tính số liệu. `WHERE`, `GROUP BY`, `SUM`, `LIMIT` cũng là cách viết mô tả, và chạy ngay cạnh dữ liệu. Chuyển
  sang stream thì phải đọc mọi đơn vào bộ nhớ để lấy vài dòng.
- **Bẫy:** SQL và Java xếp chữ khác nhau. Database này xếp `SKUA` trước `SKU-B`, `String.compareTo` thì ngược lại, nên hai sản phẩm bán
  bằng nhau có thể đổi chỗ khi chuyển từ SQL sang stream.
- **Không nên dùng khi:** bước sau cần kết quả bước trước, hoặc mỗi vòng có ghi database: giữ vòng lặp.
- **Xong khi:** số liệu báo cáo có tên, không còn `long[]` và `String[]`; phần in ra là hàm thuần từ số liệu sang chuỗi; golden master
  không đổi.
- **Tài liệu:** mục 5.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR2: đã làm ở plan S1, không làm lại ở đây
- [x] Hoàn thành file learning [`docs/learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md`](../learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)
- [x] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F6
