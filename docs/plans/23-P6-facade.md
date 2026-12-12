# P6. Facade

> **Nhóm:** Design pattern · **Thứ tự làm:** 23/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/23-P6-facade.md](../learning/23-P6-facade.md)  
> Trước: [P11. Observer](22-P11-observer.md) · Sau: [P12. Template Method](24-P12-template-method.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** một cửa vào đơn giản che một nhóm thành phần phức tạp.
- **Chỗ áp dụng:** `CheckoutService.checkout(customerId, cart, couponCodes, shippingMethod)`, gom repository, tính giá, thanh toán, phát sự kiện.
- **Nỗi đau:** CR12. Luồng checkout bị chép ở cả CLI và REST.
- **Việc làm:** CLI và REST chỉ gọi Facade; mỗi bên chỉ chuyển đổi đầu vào và đầu ra.
- **Không nên dùng khi:** Facade bắt đầu chứa logic nghiệp vụ. Khi đó nó thành God class mới; giữ nó mỏng, chỉ điều phối.
- **Xong khi:** luồng checkout chỉ được viết ở một chỗ.

## Đánh dấu hoàn thành

- [ ] Đạt dòng "Xong khi" ở trên
- [ ] Làm lại CR12 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [ ] Hoàn thành file learning [`docs/learning/23-P6-facade.md`](../learning/23-P6-facade.md)
