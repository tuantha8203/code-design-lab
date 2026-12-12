# NT1. Lưới an toàn

> **Nhóm:** Nền tảng · **Thứ tự làm:** 1/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/01-NT1-luoi-an-toan.md](../learning/01-NT1-luoi-an-toan.md)  
> Sau: [F1. Bất biến và value object](02-F1-bat-bien-va-value-object.md)

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** refactor là đổi cấu trúc mà giữ nguyên hành vi; characterization test; golden master.
- **Chỗ áp dụng:** toàn bộ code-design-lab, đặc biệt phần báo cáo chưa có test.
- **Việc làm:** chạy lại bộ test e2e của giai đoạn 1. Chụp kết quả CSV báo cáo hiện tại thành file mẫu, viết test so từng byte với file mẫu. Đo thời gian chạy toàn bộ test.
- **Xong khi:** test e2e và golden master đều xanh, chạy dưới 30 giây, gắn tag `v2-safety-net`.
- **Tài liệu:** mục 7, mục 9.1 và 9.3.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Hoàn thành file learning [`docs/learning/01-NT1-luoi-an-toan.md`](../learning/01-NT1-luoi-an-toan.md)
