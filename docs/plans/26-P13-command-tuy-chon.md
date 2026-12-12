# P13. Command (tùy chọn)

> **Nhóm:** Design pattern · **Thứ tự làm:** 26/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/26-P13-command-tuy-chon.md](../learning/26-P13-command-tuy-chon.md)  
> Trước: [F6. Biến đổi dữ liệu bằng map/filter/reduce](25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md) · Sau: [Z1. Gỡ phần thừa](27-Z1-go-phan-thua.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** đóng gói một thao tác thành object để lưu, xếp hàng, hoặc hoàn tác.
- **Chỗ áp dụng:** `AdjustPriceCommand` có `execute()` và `undo()`; lịch sử lệnh của admin.
- **Nỗi đau:** CR13.
- **Việc làm:** CLI admin đọc lệnh → tạo Command → chạy → đẩy vào lịch sử; `undo` lấy lệnh cuối ra và đảo ngược.
- **Không nên dùng khi:** thao tác không cần hoàn tác, xếp hàng hay ghi lại.
- **Xong khi:** hoàn tác được lần chỉnh giá hàng loạt gần nhất.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR13 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/26-P13-command-tuy-chon.md`](../learning/26-P13-command-tuy-chon.md)
