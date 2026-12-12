# Z1. Gỡ phần thừa

> **Nhóm:** Plan cuối · **Thứ tự làm:** 27/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/27-Z1-go-phan-thua.md](../learning/27-Z1-go-phan-thua.md)  
> Trước: [P13. Command (tùy chọn)](26-P13-command-tuy-chon.md)

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** over-engineering cũng là accidental complexity. Mỗi abstraction phải trả được cái giá của nó.
- **Chỗ áp dụng:** toàn bộ code sau 26 plan.
- **Việc làm:**
  1. Liệt kê mọi interface chỉ có một implementation và không dùng để test.
  2. Liệt kê mọi pattern không chữa nỗi đau nào trong nhật ký.
  3. Với mỗi thứ, chọn giữ (ghi lý do) hoặc inline rồi xóa.
- **Xong khi:** gỡ được ít nhất một pattern hoặc interface thừa và giải thích được vì sao nó thừa.
- **Tài liệu:** mục 1 (over-engineering), mục 9.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Hoàn thành file learning [`docs/learning/27-Z1-go-phan-thua.md`](../learning/27-Z1-go-phan-thua.md)
