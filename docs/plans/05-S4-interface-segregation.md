# S4. Interface Segregation

> **Nhóm:** SOLID · **Thứ tự làm:** 5/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/05-S4-interface-segregation.md](../learning/05-S4-interface-segregation.md)  
> Trước: [S5. Dependency Inversion](04-S5-dependency-inversion.md) · Sau: [P2. Builder](06-P2-builder.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** người dùng không nên phải phụ thuộc vào method họ không dùng. Interface nên hẹp, nhưng không vụn.
- **Chỗ áp dụng:** class `Db` với hơn 20 method.
- **Nỗi đau:** CR4. Muốn giả `Db` trong test phải viết cả 20 method.
- **Việc làm:** với mỗi nơi dùng `Db`, liệt kê các method nó thật sự gọi. Gom thành interface theo người dùng: `CouponRepository` (tìm mã, ghi lượt dùng), `CouponRepository`, `ProductCatalog`, `ReportQueries`. Lúc đầu `Db` cài đặt tất cả, rồi tách dần.
- **Bẫy:** mỗi method một interface, khiến một service phải nhận 6 tham số.
- **Xong khi:** bản giả trong test chỉ viết những method được dùng; không interface nào có method mà một người dùng của nó không gọi.
- **Tài liệu:** mục 5.2.3, 6.5.5.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/05-S4-interface-segregation.md`](../learning/05-S4-interface-segregation.md)
