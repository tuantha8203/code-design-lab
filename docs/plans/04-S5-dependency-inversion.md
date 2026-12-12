# S5. Dependency Inversion

> **Nhóm:** SOLID · **Thứ tự làm:** 4/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/04-S5-dependency-inversion.md](../learning/04-S5-dependency-inversion.md)  
> Trước: [S1. Single Responsibility](03-S1-single-responsibility.md) · Sau: [S4. Interface Segregation](05-S4-interface-segregation.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** nghiệp vụ không phụ thuộc hạ tầng; cả hai phụ thuộc một abstraction do phía nghiệp vụ định nghĩa. Đi kèm: dependency injection qua constructor, composition root, Repository.
- **Chỗ áp dụng:** phần tính giá và checkout đang gọi thẳng `Db`, `FakePay` và `System.currentTimeMillis()`.
- **Nỗi đau:** CR4. Không test được tính giá mà không có database.
- **Việc làm:**
  1. Package nghiệp vụ (`shop.pricing`, `shop.order`) định nghĩa `CouponRepository`, `Clock`, `Notifier`.
  2. Package `shop.infra` chứa `JdbcCouponRepository`, `ConsoleEmailNotifier`, và cài đặt các interface đó.
  3. Nhận dependency qua constructor; ghép mọi thứ trong `Main`, không dùng framework. Gỡ singleton `Db.getInstance()` nếu có.
  4. Viết bản in-memory cho test.
- **Bẫy:** tạo interface cho mọi class, kể cả class chỉ có một implementation và không cần thay khi test.
- **Xong khi:** package nghiệp vụ không import `java.sql` hay `shop.infra` (kiểm bằng grep hoặc ArchUnit); làm xong CR4.
- **Tài liệu:** mục 3.6.1, 5.2.3, 6, 10.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR4 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/04-S5-dependency-inversion.md`](../learning/04-S5-dependency-inversion.md)
