# F6. Biến đổi dữ liệu bằng map/filter/reduce

> **Nhóm:** OOP và FP · **Thứ tự làm:** 25/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md](../learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)  
> Trước: [P12. Template Method](24-P12-template-method.md) · Sau: [P13. Command (tùy chọn)](26-P13-command-tuy-chon.md)

**Về nhóm OOP và FP:** Mỗi plan là một chỗ phải chọn. Làm cả hai phương án, mỗi phương án một nhánh git, cùng giải một bài tập, rồi viết ADR ghi lựa chọn và lý do. Không có phương án đúng cho mọi chỗ: mục tiêu là biết câu hỏi nào quyết định lựa chọn.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** xử lý tập dữ liệu như chuỗi phép biến đổi trên dữ liệu bất biến, thay cho vòng lặp với biến cộng dồn.
- **Chỗ áp dụng:** báo cáo doanh thu theo ngày, top 5 sản phẩm, tổng tiền giảm theo mã (sau P12).
- **Nỗi đau:** CR2 (báo cáo tự tính lại tiền giảm); vòng lặp lồng nhau dùng `HashMap` cộng dồn.
- **Phương án vòng lặp:** `for` cùng `HashMap`, sắp xếp bằng tay.
- **Phương án FP:** `stream()` với `groupingBy`, `summingLong`, `sorted`, `limit` trên danh sách đơn đã lưu.
- **Bài tập so sánh:** viết "top 5 sản phẩm" theo cả hai cách. So số dòng và số chỗ có thể sai (lệch một, quên reset biến). Tìm một chỗ mà vòng lặp lại dễ đọc hơn stream.
- **Xong khi:** báo cáo là hàm thuần từ `List<OrderRecord>` sang `Report`; golden master vẫn xanh.
- **Tài liệu:** mục 5.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR2 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md`](../learning/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)
- [ ] Viết ADR trong `docs/adr/` cho lựa chọn ở plan F6
