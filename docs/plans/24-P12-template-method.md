# P12. Template Method

> **Nhóm:** Design pattern · **Thứ tự làm:** 24/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/24-P12-template-method.md](../learning/24-P12-template-method.md)  
> Trước: [P6. Facade](23-P6-facade.md) · Sau: [F6. Biến đổi dữ liệu bằng map/filter/reduce](25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** lớp cha cố định khung các bước, lớp con điền những bước khác nhau.
- **Chỗ áp dụng:** `ReportExporter` với khung `header → rows → footer`; `CsvExporter` và `JsonExporter` kế thừa.
- **Nỗi đau:** CR9.
- **Việc làm:** làm bằng Template Method trước, rồi viết lại bằng composition (inject một `Formatter`) để so sánh. Đây là ví dụ thật cho câu "ưu tiên composition hơn inheritance".
- **Không nên dùng khi:** các định dạng không thật sự có chung khung.
- **Xong khi:** thêm một định dạng mới chỉ thêm một class; có ghi chú so sánh với cách composition.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR9 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/24-P12-template-method.md`](../learning/24-P12-template-method.md)
