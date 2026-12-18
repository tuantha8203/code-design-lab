# CR14: Flash sale theo khung giờ

- **Nhánh:** `refactor`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Vai trò:** bài kiểm tra cuối. Chưa plan nào chuẩn bị cho yêu cầu này.

## Yêu cầu

Marketing muốn bán giá sốc trong một khung giờ, ví dụ giảm 30% từ 20h đến 22h. Tới giờ thì giá tự giảm, hết giờ thì giá tự về như cũ,
không ai phải bấm gì. CR13 không làm được việc này, vì `price discount` và `price undo` đều cần người gõ lệnh đúng lúc.

### 1. Lệnh mới

| Lệnh                                         | Kết quả                                     | Nghĩa                               |
|----------------------------------------------|---------------------------------------------|-------------------------------------|
| `flash add <%> <từ> <đến> <sku1> <sku2> ...` | `OK flash <%>% <n> products <từ> <đến>`     | Đặt lịch flash sale cho nhiều SKU   |
| `flash add <%> <từ> <đến> all`               | `OK flash <%>% <n> products <từ> <đến>`     | Đặt lịch cho mọi sản phẩm đang có   |

- `<từ>`, `<đến>` viết dạng `2026-12-20T20:00`, theo giờ của máy chủ.
- `%` từ 1 đến 90, nếu không thì `ERROR INVALID_PERCENT`.
- `<đến>` phải sau `<từ>`, nếu không thì `ERROR INVALID_TIME_RANGE`.
- Có SKU không tồn tại thì `ERROR PRODUCT_NOT_FOUND`, và không SKU nào được đặt lịch.
- Lịch được lưu lại, khởi động lại chương trình vẫn còn.

### 2. Giá trong giờ flash sale

- Giá flash = `giá hiện tại × (100 − %) / 100`, làm tròn xuống, tính trên **một** sản phẩm.
- Khung giờ **tính cả** lúc `<từ>`, **không tính** lúc `<đến>`. Đúng 22:00 là hết giảm.
- Nhiều flash sale trùng giờ trên cùng một SKU thì lấy mức giảm **lớn nhất**, không cộng dồn.
- Giá được tính tại lúc gõ lệnh. Xem giỏ lúc 21:59 rồi đặt hàng lúc 22:01 thì trả giá thường.

### 3. Ảnh hưởng tới phần khác

- `cart show`, `checkout`, và hai endpoint tương ứng của REST đều tính theo giá flash, và luôn cho cùng một kết quả.
- Mã giảm giá tính trên giá flash, kể cả đơn tối thiểu và sản phẩm được tặng của `BUY2GET1`.
- Đơn hàng ghi giá flash vào từng dòng. Hết giờ thì đơn đã đặt không đổi; hủy đơn thì hoàn đúng số tiền đã trả.
- `product show` và `GET /products/{sku}` vẫn hiện giá thường.
- `price set`, `price discount`, `price undo` đổi giá thường như cũ. Flash sale không nằm trong lịch sử undo.

### Ngoài phạm vi

Dừng flash sale sớm, xem danh sách flash sale, giới hạn số lượng bán giá flash, lặp lại hằng ngày.

### Ví dụ

SKU1 giá 150.000, SKU2 giá 400.000, phí ship 30.000, đang trong giờ flash sale 30% cho SKU1.

| Tình huống                                              | Kết quả                                                 |
|---------------------------------------------------------|---------------------------------------------------------|
| Giỏ 2 × SKU1                                            | `subtotal=210000`, `total=240000`                       |
| Giỏ 2 × SKU1, mã `SALE10` (10%, tối đa 50.000)          | `discount=21000`, `total=219000`                        |
| Giỏ 2 × SKU1, mã đòi đơn tối thiểu 300.000              | `ERROR COUPON_MIN_ORDER_NOT_MET`                        |
| Giỏ 3 × SKU1, mã `BUY2GET1`                             | `subtotal=315000`, `discount=105000`, `total=240000`    |
| Giỏ 1 × SKU2                                            | `subtotal=400000`, không giảm                           |
| Thêm một flash sale 50% cho `all`, trùng giờ            | SKU1 còn 75.000, không phải 52.500                      |
| Sản phẩm giá 99.999, giảm 30%                           | 69.999                                                  |

### Test

| Test                                                | Kiểm tra                                                                                 |
|-----------------------------------------------------|------------------------------------------------------------------------------------------|
| `flashPriceInCartAndCheckout`                       | Đang trong giờ → `cart show` và `checkout` cùng ra 240.000                               |
| `flashNotStartedOrEnded`                            | Chưa tới giờ, hoặc đã hết giờ → giá thường                                               |
| `flashOnlyForChosenSkus` / `flashAll`               | SKU không được chọn giữ giá / `all` → mọi sản phẩm đều giảm                              |
| `flashRoundsDownPerItem`                            | 2 × 99.999, giảm 30% → 139.998                                                           |
| `overlappingFlashTakesTheBiggest`                   | 30% và 50% trùng giờ → chỉ giảm 50%                                                      |
| `couponOnFlashPrice` / `couponMinOrderOnFlashPrice` | Ví dụ dòng 2 / dòng 3                                                                    |
| `buyTwoGetOneOnFlashPrice`                          | Ví dụ dòng 4                                                                             |
| `orderKeepsFlashPrice`                              | `report export json` ghi `"unitPrice":105000`; hủy đơn hoàn đúng số đã trả               |
| `productShowKeepsListPrice`                         | `product show` vẫn ra 150.000                                                            |
| `flashFollowsPriceChanges`                          | `price set SKU1 100000` trong giờ flash 30% → 70.000; `price undo` → 105.000             |
| `flashIsAllOrNothing`                               | `SKU1 NOPE` → `PRODUCT_NOT_FOUND`, SKU1 giữ giá thường                                   |
| `flashInvalidPercent` / `flashInvalidTimeRange`     | 0% và 95% → `INVALID_PERCENT` / `<đến>` trước hoặc bằng `<từ>` → `INVALID_TIME_RANGE`    |
| `flashSurvivesRestart`                              | Tạo `Main` mới trên cùng database → vẫn giảm                                             |
| `flashPriceInApi`                                   | `GET /carts/alice` ra 240.000, `GET /products/SKU1` vẫn ra 150.000                       |
| Unit test với đồng hồ cố định                       | 20:00 có giảm, 21:59:59 có giảm, 22:00 hết giảm                                          |

Test đầu-cuối dùng khung giờ rất rộng (từ năm 2000 tới năm 2099) hoặc đã qua hẳn, để không phụ thuộc vào giờ chạy test.

## Phân tích

### Giá flash nên chen vào đâu

| Cách                                                                 | Vấn đề                                                                                                                                      |
|----------------------------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| Lớp bọc quanh `ProductRepository`, trả về sản phẩm đã có giá flash   | Ít dòng nhất nhưng sai: `product show` hiện giá flash, và `price set` nhớ giá flash làm giá cũ, undo xong là mất giá thường                  |
| Thêm một loại `Discount` cho `PriceCalculator`                       | Tiền giảm hiện ở `discount=` chứ không nằm trong `subtotal`; dòng hàng của đơn vẫn ghi giá thường; chiếm chỗ của mã giảm giá                  |
| Đổi giá thật lúc tới giờ, đổi lại lúc hết giờ                        | Cần một tiến trình chạy nền. Chương trình tắt đúng lúc 22:00 thì giá không về như cũ                                                         |
| **Tính giá flash lúc dựng dòng hàng (`OrderLine.unitPrice`)**        | Phải sửa chỗ dựng dòng hàng, và chỗ đó đang có hai bản                                                                                      |

Chọn cách cuối. Mọi thứ phía sau (`PriceCalculator`, mã giảm giá, phí ship, lưu đơn, xuất JSON, điểm thưởng) đều đọc `unitPrice`, nên tự
đúng mà không cần biết có flash sale.

### Chỗ thiết kế hiện tại gây khó

Đoạn đổi giỏ hàng thành `OrderLine` có **hai bản**, ở `CartService.showCart` và `OrderService.checkout`. Nó đã được ghi ở phần để ngỏ của
P6. Sửa một bản mà quên bản kia thì giỏ báo 240.000 còn đơn thu 330.000, đúng loại lỗi của CR2. Vì vậy phải gộp hai bản trước.

Luật "giảm từ 1% tới 90%, làm tròn xuống" cũng sắp có bản thứ hai, vì `PriceService` đang giữ bản thứ nhất.

### Thời gian

- Đọc đồng hồ **một lần** cho cả giỏ. Đọc riêng từng sản phẩm thì giỏ tính lúc 22:00 có thể nửa giá flash, nửa giá thường.
- `Clock` đã được truyền vào service từ trước, nên thử được mốc 20:00 và 22:00 bằng đồng hồ cố định.
- Luật "đang trong giờ" và "lấy mức lớn nhất" viết bằng Java trong `model`, không viết trong SQL, để test được mà không cần database.

## Giải pháp đề xuất

### Bước 1: dọn đường, không đổi hành vi

- `service/CartLines` (mới): đổi danh sách `CartItem` thành danh sách `OrderLine`. `CartService` và `OrderService` cùng gọi vào đây.
- `model/PriceCut` (mới): phần trăm giảm từ 1 tới 90, và cách tính giá sau giảm. `PriceService` dùng nó thay cho hai hằng số của mình.

### Bước 2: CR14

- `model/FlashSale` (mới): `record` gồm SKU, `PriceCut`, lúc bắt đầu, lúc kết thúc; biết mình có đang chạy tại một thời điểm hay không.
- `repository/FlashSaleRepository` (mới), bản JDBC trong `infra`, bản giả cho test, và migration `V12` tạo bảng `flash_sales`, mỗi SKU một
  dòng.
- `service/FlashSaleService` (mới): kiểm tra rồi đặt lịch, cả lô trong một transaction.
- `CartLines`: lấy thêm flash sale và giờ hiện tại để ra giá của từng dòng.
- `controller/FlashCommands` (mới), `ErrorCode.INVALID_TIME_RANGE`, và phần nối dây trong `Main`.

## Dự đoán trước khi làm

Dự đoán này rút ra từ phần phân tích ở trên, không phải do người học tự đoán. Cột "Thực tế" điền sau khi làm xong.

| Câu hỏi                                            | Dự đoán                                                                                                                  | Thực tế |
|----------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------|---------|
| Những file code cũ nào phải sửa ở bước 1?          | `CartService`, `OrderService`, `PriceService`, `Main`                                                                    | Đúng: `CartService`, `OrderService`, `PriceService`, `Main` |
| Những file code cũ nào phải sửa ở bước 2?          | `Main`, `ErrorCode`, `ApiController`; thêm `CartLines` vừa tạo ở bước 1                                                  | Đúng: `Main`, `ErrorCode`, `ApiController`, `CartLines` |
| Những file mới nào ở bước 2?                       | `FlashSale`, `FlashSaleRepository` và bản JDBC, `FlashSaleService`, `FlashCommands`, migration                           | Đúng: 5 class và `V12` |
| `PriceCalculator` có phải sửa không?               | Không. Nó chỉ đọc `unitPrice`, không quan tâm giá đó từ đâu ra                                                           | Đúng: 0 dòng |
| `OrderService.checkout` có phải sửa không?         | Có ở bước 1, để dùng chung `CartLines`. Không ở bước 2                                                                   | Đúng: bước 1 +4 -11, bước 2 là 0 dòng |
| `ApiController` có phải sửa không?                 | Một dòng, vì `switch` trên `ErrorCode` bắt chọn status cho mã lỗi mới. Các endpoint thì không                            | Đúng: 1 dòng, compiler nhắc |
| `ShopController` có phải sửa không?                | Không. Nhóm lệnh mới là một class và một dòng trong `Main`                                                               | Đúng: 0 dòng |
| Plan nào giúp nhiều nhất?                          | F3 (tính giá là hàm thuần) và P13 (nhóm lệnh); `Clock` truyền vào giúp phần test                                          | Đúng, và thêm P6: `switch` không có `default` |
| Chỗ nào thiết kế hiện tại sẽ gây khó?              | Đoạn dựng `OrderLine` có hai bản                                                                                         | Đúng. Không thấy chỗ nào khác |

## Kết quả

| Chỉ số                                  | Bước 1: dọn đường      | Bước 2: CR14                                                          |
|-----------------------------------------|------------------------|-----------------------------------------------------------------------|
| File code cũ phải sửa                   | 4                      | 4, trong đó có `CartLines` vừa tạo                                    |
| File mới                                | 2 class                | 5 class + 1 migration                                                 |
| File test                               | 2 sửa                  | 6: 4 sửa + 2 mới                                                      |
| Số dòng                                 |                        | +471 -7 (code cũ +20 -4)                                              |
| Đoạn `git diff -U0` trong code cũ       |                        | 12                                                                    |
| Dòng đổi trong luật tính giá và mã giảm | 0                      | 0                                                                     |
| Bug                                     | 0                      | 0 bug tới được test đầu-cuối; 1 lỗi biên dịch trong test mới          |

17 test đầu-cuối mới: 15 test đỏ trước khi viết code. `flashNotStartedOrEnded` và `flashOnlyForChosenSkus` xanh sẵn vì chúng kiểm tra giá
**không** đổi.

### Chạm vào những plan nào

| Plan                                   | Giúp gì ở CR14                                                                                                |
|----------------------------------------|---------------------------------------------------------------------------------------------------------------|
| F3 (tính giá là hàm thuần), S1         | Giá mới chỉ là một `unitPrice` khác. Mã giảm giá, phí ship, đơn tối thiểu tự đúng                             |
| S5 (Dependency Inversion)              | `Clock` và repository truyền vào, nên thử được 20:00 và 22:00 mà không cần database hay chờ tới giờ           |
| F1 (`Order` bất biến)                  | Đơn giữ giá lúc đặt; hết giờ flash thì đơn cũ không đổi, hoàn tiền đúng số đã trả                             |
| P13 (nhóm lệnh)                        | Lệnh mới là một class và một dòng trong `Main`                                                                |
| P6 (REST và `switch` không `default`)  | REST có giá flash mà không sửa endpoint nào; compiler nhắc chọn status cho `INVALID_TIME_RANGE`               |
| NT1 (golden master)                    | Gộp hai bản dựng dòng hàng mà biết chắc giá cũ không đổi                                                      |

### Cái giá còn lại

- Mỗi dòng trong giỏ thêm một câu truy vấn `flash_sales`, và đọc cả những đợt đã qua.
- Chưa dừng sớm được một đợt đặt nhầm, ngoài cách sửa thẳng trong database.
- Giờ lấy theo máy chủ. Máy chủ đổi múi giờ thì flash sale chạy lệch.
- `OrderService` có 9 tham số.
