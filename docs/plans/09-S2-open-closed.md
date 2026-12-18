# S2. Open/Closed

> **Nhóm:** SOLID · **Thứ tự làm:** 9/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/09-S2-open-closed.md](../learning/09-S2-open-closed.md)  
> Trước: [F4. Exception hay Result](08-F4-exception-hay-result.md) · Sau: [P1. Factory](10-P1-factory.md)

**Về nhóm SOLID:** Mỗi nguyên tắc một plan. Với mỗi plan, câu cần trả lời được ở cuối là: nguyên tắc này làm loại thay đổi nào rẻ đi trong code-design-lab, và bạn đo được điều đó ở CR nào.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Kiến thức:** thêm hành vi mới bằng cách thêm code, không sửa code cũ. Chỉ "mở" được theo một chiều thay đổi.
- **Chỗ áp dụng:** các loại mã giảm giá, ở `PriceCalculator.discountOf` và constructor của `Coupon`.
- **Nỗi đau:** CR1. Bản thô phải chèn `if` ở 2 nơi. Plan S1 đã gom về một nơi, nhưng còn lại:
    - Thêm một loại mã vẫn phải mở `discountOf` đang chạy đúng ra để chèn `if`.
    - `discountOf(coupon, subtotal) → Money` không vừa với loại mới: `BUY2GET1` cần từng dòng hàng, `FREESHIP` cần đổi phí ship.
    - Kiến thức về `PERCENT` nằm ở hai file: cách tính ở `PriceCalculator`, luật "không quá 100" ở `Coupon`.
- **Việc làm:**
  1. Interface `Discount` trong `model`, có method `apply(PriceBreakdown before, List<OrderLine> lines) → PriceBreakdown`. Hai class `PercentDiscount`, `FixedDiscount`, mỗi class tự giữ luật của mình.
  2. `Coupon` đổi `type`, `value`, `maxDiscount` thành một `Discount` bằng một `switch`, ở một chỗ duy nhất. `PriceCalculator` chỉ gọi `apply`, không còn so sánh `type`. Bước 1 và 2 không đổi hành vi: file golden không được đổi.
  3. Làm lại CR1: thêm `FreeShippingDiscount`, `BuyTwoGetOneDiscount` và 7 test của CR1. Đếm số file phải chạm.
- **Giữ nguyên:**
    - Hạn dùng, đơn tối thiểu, số lượt ở lại `PriceCalculator.checkUsable`: chúng áp dụng như nhau cho mọi loại mã.
    - Loại mã lạ vẫn lưu được và giảm 0 đồng. Plan [P1. Factory](10-P1-factory.md) quyết định có từ chối không.
- **Bẫy:** dựng sẵn điểm mở rộng cho thứ chưa ai yêu cầu, ví dụ interface cho phí ship khi chỉ có một mức phí.
- **Xong khi:** `PriceCalculator` không còn nhắc tới loại mã nào; thêm một loại mã mới chạm tối đa 2 file code: class mới và `switch` trong `Coupon`.
- **Tài liệu:** mục 5.2.3, 5.4.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR1 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/09-S2-open-closed.md`](../learning/09-S2-open-closed.md)
