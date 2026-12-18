# ADR 02. Tính giá là hàm thuần

> **Plan:** [F3. Hàm thuần](../plans/07-F3-ham-thuan-functional-core-imperative-shell.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận

## Bối cảnh

`PricingService` đọc mã, đếm lượt dùng và xem ngày ngay trong lúc kiểm tra luật và tính tiền. Sau S5, database đã thay được
bằng class giả, nhưng muốn test một phép tính vẫn phải dựng 2 class giả, một đồng hồ đứng yên, và cất mã vào kho giả để
`PricingService` lấy ra lại.

## Các phương án

| | OOP: service đọc dữ liệu khi cần | FP: lõi thuần, vỏ lấy dữ liệu |
|---|---|---|
| Đầu vào của phép tính | Một phần ẩn trong repository và đồng hồ | Nằm hết trong tham số |
| Class giả để test luật và phép tính | 2 (86 dòng), cộng đồng hồ đứng yên | 0 |
| Nói "khách đã dùng mã" trong test | Tạo một đơn hàng giả | `new CouponFacts(coupon, 1, 1)` |
| Query khi mã hết hạn hoặc chưa đủ đơn tối thiểu | 1 | 3 |
| Query khi mã hợp lệ | 3 | 3 |
| Số class | 1 | 3 (`PricingService`, `PriceCalculator`, `CouponFacts`) |

Số query đếm từ code, không đo thời gian. Hai phương án được so sánh trên cùng một nhánh: bản OOP là code trước plan này,
xem commit trước đó.

## Quyết định

Chọn **FP**. `PriceCalculator.price(lines, facts, today)` là hàm thuần, chứa mọi luật mã và cách tính tiền.
`PricingService` là vỏ: đọc mã, đếm lượt, xem ngày, rồi gọi lõi.

Lý do: luật khuyến mãi là phần hay đổi nhất và nhiều ca biên nhất, nên cần test nhanh và nhiều. Dữ liệu nó cần thì ít và
biết trước: một mã, hai con số, một ngày.

## Cái giá

- Mã bị từ chối vì hết hạn hoặc chưa đủ đơn tối thiểu vẫn bị đếm lượt, tốn thêm 2 query.
- Muốn hiểu trọn việc tính giá phải đọc 2 class thay vì 1.
- Lõi vẫn báo lỗi bằng exception. Plan F4 xem lại chuyện này.

## Khi nào xem lại

- Một luật mới cần dữ liệu đắt, hoặc chỉ biết cần dữ liệu nào sau khi đã tính một phần.
- Hai query thừa thành vấn đề đo được. Khi đó có thể gộp hai lần đếm thành một query, chỉ sửa vỏ.
