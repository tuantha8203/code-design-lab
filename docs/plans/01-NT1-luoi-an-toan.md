# NT1. Lưới an toàn

> **Nhóm:** Nền tảng · **Thứ tự làm:** 1/27 · **Spec:** [../spec.md](../spec.md) ·
> **Learning:** [../learning/01-NT1-luoi-an-toan.md](../learning/01-NT1-luoi-an-toan.md)  
> Sau: [F1. Bất biến và value object](02-F1-bat-bien-va-value-object.md)

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** refactor là đổi cấu trúc mà giữ nguyên hành vi; characterization test; golden master; loại bỏ phần
  không ổn định trước khi so sánh.
- **Chỗ áp dụng:** toàn bộ code-design-lab. Báo cáo đã có 5 test e2e nhưng chỉ với 2 đơn; phần tính tiền chỉ được kiểm
  tra qua từng kịch bản riêng lẻ.
- **Việc làm:**
    - Tạo nhánh `refactor` từ `main` (đã có `NOTES.md`).
    - Chạy lại 31 test e2e, ghi thời gian chạy.
    - Viết một test golden master: dựng bộ dữ liệu lớn (nhiều sản phẩm, nhiều khách, PERCENT có và không chạm trần,
      FIXED lớn hơn tạm tính, đơn không mã), chạy đủ 4 báo cáo, ghép kết quả thành một chuỗi.
    - Thay ngày hôm nay bằng `<TODAY>` trước khi so sánh, vì `created_on` lấy từ `LocalDate.now()`.
    - Lần chạy đầu: ghi kết quả ra `src/test/resources/golden/reports.txt`, đọc lại, kiểm tra bằng tay vài con số. Từ
      lần sau: so từng byte với file mẫu.
    - Thử phá: sửa tạm công thức discount, chắc chắn golden master đỏ, rồi hoàn tác.
- **Xong khi:** 31 test e2e và golden master đều xanh, toàn bộ chạy dưới 30 giây, gắn tag `v2-safety-net`.
- **Tài liệu:** mục 7, mục 9.1 và 9.3.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Hoàn thành file learning [`docs/learning/01-NT1-luoi-an-toan.md`](../learning/01-NT1-luoi-an-toan.md)