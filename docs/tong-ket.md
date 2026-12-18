# Tổng kết code-design-lab

> **Trạng thái:** bản nháp. Số liệu lấy từ [nhật ký đau](nhat-ky-dau.md), các file learning và ADR. Phần giải thích cần được đọc lại và
> viết lại bằng lời của mình.

## Câu trả lời ngắn

Thiết kế mới **không** làm code ít đi, cũng **không** làm mỗi CR chạm ít file hơn. Nó làm được ba việc:

1. Tính năng mới chủ yếu là **thêm file mới**, ít phải sửa code đang chạy đúng.
2. Mỗi luật nghiệp vụ chỉ còn **một bản**.
3. Nhiều chỗ quên trước đây im lặng, giờ **không biên dịch được** hoặc có test bắt.

Cái giá là nhiều file hơn, nhiều lớp phải đi qua khi đọc, và có những CR tốn công hơn bản thô.

## Trước và sau

| Chỉ số                         | Bản thô (`naive-cr`, 13 CR) | Bản refactor (14 CR) |
|--------------------------------|-----------------------------|----------------------|
| File code chính                | 31                          | 125                  |
| Dòng code chính                | 2.888                       | 4.285                |
| Dòng code test                 | 1.794                       | 6.619                |
| Số test                        | 167                         | 405                  |
| Interface                      | 0                           | 18                   |
| `OrderService`                 | 292 dòng                    | 108 dòng             |
| Bản sao của 5 luật áp mã       | 4                           | 1                    |
| Bug gặp khi làm CR             | 3                           | 1, test bắt được     |

### Dòng phải đổi trong code cũ

| CR                               | Bản thô   | Bản refactor |
|----------------------------------|-----------|--------------|
| CR1, thêm loại mã                | +28       | +2           |
| CR3, áp hai mã                   | +145 -56  | +121 -51     |
| CR5, thêm cổng thanh toán        | +49 -1    | +26 -3       |
| CR7, hủy đơn                     | +158 -42  | +105 -14     |
| CR8, log, thử lại, cache         | +220 -52  | +47 -6       |
| CR9, xuất JSON                   | +130 -13  | +12 -4       |
| CR10, nhiều cách giao            | +85 -16   | +75 -16      |
| CR11, luật trước checkout        | +157 -1   | +90 -9       |

Giảm mạnh nhất ở CR1, CR8 và CR9, những CR **thêm một loại của thứ đã có**. Giảm ít ở CR3 và CR10, những CR **đổi một giả định nằm ở mọi
tầng** hoặc phải thêm bảng, lệnh và cột mới.

### Những con số này không chứng minh được gì

- Số file tăng ở 12 trên 13 CR, và bằng nhau ở CR12.
- Cột "số chỗ phải sửa" trong nhật ký dùng hai cách đếm (chỗ, và đoạn diff), nên không cộng lại để so hai bản được.
- Phạm vi không phải lúc nào cũng bằng nhau. CR7 và CR8 ở bản refactor được đo khi chưa có SMS, và không tính các bước dọn đường.
- Thời gian không được đo. Làm lần hai cũng dễ hơn lần một vì đã biết yêu cầu.
- CR14 chỉ làm trên bản refactor, nên không có số của bản thô để so.

## SOLID làm rẻ loại thay đổi nào

| Nguyên tắc                | Thay đổi rẻ đi                             | Số liệu                                                                                   | Chỗ không rẻ đi                                                  |
|---------------------------|--------------------------------------------|-------------------------------------------------------------------------------------------|------------------------------------------------------------------|
| S, Single Responsibility  | Đổi hoặc thêm một luật áp mã               | Thêm luật thứ sáu: 4 chỗ ở bản thô, còn 1                                                 | Riêng CR2 tốn 12 chỗ thay vì 5, vì phải trả tiền gom code trước  |
| O, Open/Closed            | Thêm một loại mã giảm giá                  | CR1: chèn 28 dòng vào code cũ, còn 2; số chỗ sửa từ 6 còn 1                               | Thêm một thao tác cho mọi loại: 5 chỗ (ADR 04)                   |
| L, Liskov Substitution    | Thêm một cổng thanh toán mà tin được nó    | Cổng được kiểm tra theo hợp đồng: 0/3 thành 3/3. Cổng mới chỉ cần 1 class test kế thừa    | Không làm code chạy thật ngắn đi                                 |
| I, Interface Segregation  | Viết class giả, thêm báo cáo               | Method giả chỉ để ném lỗi: 3 còn 0. Class giả phải sửa khi thêm báo cáo: 1 còn 0          | Lợi ích nhỏ. Một interface tách ra ở đây đã bị gỡ ở Z1           |
| D, Dependency Inversion   | Viết unit test, thử mốc thời gian          | CR4: file code chính phải sửa từ 1 còn 0. `checkout` từ 0 lên 4 unit test                 | `Main` dài ra vì phải nối mọi thứ                                |

Ở CR14, nhờ `Clock` được truyền vào (D) mà thử được đúng 20:00 và 22:00 không cần chờ.

## Pattern: chữa gì, thay bằng gì, tốn gì

### Đang dùng

| Pattern                 | Nỗi đau                                                          | Phương án thay thế                                | Cái giá                                                                       |
|-------------------------|------------------------------------------------------------------|---------------------------------------------------|-------------------------------------------------------------------------------|
| Strategy                | CR10: 3 hàm có `if` theo tên cách giao                           | Giữ `if`, hoặc một `Map` các hàm                  | Mỗi cách giao một class; chỉ làm rẻ phần tính, không rẻ phần lưu              |
| Factory                 | Mã loại lạ được nhận rồi giảm 0 đồng                             | `switch` ngay trong `Coupon`                      | Vẫn phải thêm một dòng khi có loại mới                                        |
| Adapter                 | CR5: SDK QuickPay có callback và mã số riêng                     | Gọi thẳng SDK trong `PaymentService`              | Một class chỉ để dịch                                                         |
| Decorator               | CR8: log, thử lại và cache lặp ở 2–3 class                       | Viết thẳng trong từng class                       | Thứ tự bọc phải tự nhớ; thêm một hàm vào interface là sửa mọi lớp bọc         |
| Chain of Responsibility | CR11: thêm 49 dòng vào `OrderService`, giờ là 0                  | Chuỗi `if` trong `checkout`                       | 9 file code mới; thứ tự nằm ở `Main`, cần test riêng                          |
| Observer                | CR6: thêm kênh thứ tư phải chạm 6 chỗ, giờ là 2                  | Gọi thẳng trong `checkout`                        | Người nghe hỏng thì đơn vẫn `OK`; khó lần theo luồng chạy hơn                 |
| Facade                  | CR12: CLI và REST cần cùng một cửa vào                           | Mỗi bên tự gọi các bước                           | Không thêm gì, vì `OrderService` đã là Facade sẵn                             |
| Command                 | CR13: undo, làm lại; `ShopController` nhận 13 tham số            | Lưu giá cũ trong `PriceService` như bản thô       | Lịch sử mất khi tắt chương trình                                              |
| Builder (chỉ trong test) | Muốn "mã hết hạn hôm qua" phải nêu 6 giá trị, giờ là 1          | Hàm phụ trong từng class test                     | 110 dòng                                                                      |

### Đã thử và không dùng

| Pattern         | Vì sao không                                                                                                          |
|-----------------|-----------------------------------------------------------------------------------------------------------------------|
| Composite       | CR3 cần kiểm tra luật xen giữa các mã. Một danh sách và một vòng lặp làm được, nên chỉ giữ ý tưởng "một hay nhiều như nhau" |
| Specification   | Nỗi đau (luật bị chép 4 bản) đã được S1 và F3 chữa                                                                     |
| State           | Đã dùng ở P10 rồi gỡ ở F7: 6 file, 97 dòng thành một `enum` 26 dòng                                                    |
| Template Method | CSV và JSON không có chung khung thật. Chỉ dùng ở các contract test                                                    |

## OOP hay FP

| ADR | Chọn                                     | Câu hỏi quyết định                                                    |
|-----|------------------------------------------|-----------------------------------------------------------------------|
| 01  | `Order` là `record` bất biến             | Có nơi nào giữ object lâu và cần thấy thay đổi ngay không?            |
| 02  | Tính giá là hàm thuần                    | Dữ liệu cần dùng có ít và biết trước không?                           |
| 03  | Lỗi nghiệp vụ là exception               | Người gọi có phản ứng khác nhau theo từng lỗi không?                  |
| 04  | Giữ interface cho loại mã                | Loại hay thao tác, thứ nào được thêm thường hơn?                      |
| 05  | Giữ class, tách hàm khi có chỗ dùng thứ hai | Có trạng thái thay đổi, hay nhiều hàm phải đi cùng nhau không?     |
| 06  | `enum` cho trạng thái đơn                | Mỗi trạng thái có dữ liệu hay cách xử lý riêng không?                 |
| 07  | SQL tính số liệu, stream đổi thành chữ   | Dữ liệu đang ở đâu, bước sau có cần kết quả bước trước không?         |

Không bên nào thắng hẳn. Phần tính toán nghiêng về FP, phần có nhiều loại thay được cho nhau nghiêng về OOP.

## Những luật phải tự nhớ

Bản thô để lại 11 luật mà code không nhắc. Sau refactor:

- **4 luật không còn phải nhớ:** hai bản luật áp mã; nhánh `if` theo tên cổng; các chỗ tạo `Order`; hàm thiếu trong class giả.
- **5 luật được nhắc một phần:** bước ngược lại khi hủy đơn (chỉ nhắc với việc phụ); xóa cache; đếm truy vấn; vị trí của luật trước
  checkout; lệnh mới ở cả CLI và REST.
- **2 luật vẫn phải nhớ:** lọc đơn đã hủy trong truy vấn; đổi định dạng CSV / JSON thì báo bên đang đọc file.

## Bài học lớn nhất

1. **Nỗi đau trước, pattern sau.** Bốn pattern đã bị từ chối hoặc gỡ ra vì nỗi đau không có thật, hoặc đã được chữa ở chỗ khác.
2. **Refactor làm rẻ một loại thay đổi, không làm rẻ mọi thay đổi.** Phải đoán loại nào sẽ tới, và lịch sử thay đổi là căn cứ tốt nhất.
3. **Phần tính thuần đáng giá nhất.** CR14 đổi giá bán mà `PriceCalculator` không sửa dòng nào.
4. **Nợ để ngỏ sẽ quay lại đòi.** Hai bản dựng dòng hàng được ghi lại ở P6, và là chỗ duy nhất cản CR14.
5. **Test đi trước thiết kế.** Golden master cho phép đổi cấu trúc mà biết chắc hành vi không đổi.

## Còn để ngỏ

- `checkout` và `cancelOrder` không có transaction.
- CLI và REST dùng chung một khóa, nên mọi lệnh chạy tuần tự.
- Lịch sử undo nằm trong bộ nhớ.
- `OrderService` có 9 tham số.
- Chưa dừng sớm được một đợt flash sale.

## Tự kiểm tra

Trả lời không nhìn tài liệu, rồi sửa lại các phần trên bằng lời của mình.

1. Thêm loại mã "giảm 20% cho sản phẩm thứ hai" thì chạm những file nào? Nguyên tắc nào làm nó rẻ?
2. Vì sao CR3 trên bản refactor vẫn phải sửa nhiều chỗ?
3. Vì sao State bị gỡ mà Strategy thì được giữ?
4. Khi nào một việc sau khi đặt hàng **không** nên là người nghe sự kiện?
5. Nếu dự án này chỉ dừng ở CR2, những plan nào là thừa?

## Đáp án gợi ý

Đọc sau khi đã tự trả lời. Câu 5 là nhận định, có thể nghĩ khác.

1. **Mã "giảm 20% cho sản phẩm thứ hai"** (hiểu là cái thứ hai của cùng một SKU). Thêm một class cài `Discount` và test của nó, sửa một
   dòng trong `DiscountFactory`. `PriceCalculator`, `CartService`, `OrderService` và database không đổi. Open/Closed làm nó rẻ; S1 và F3 dọn
   đường trước, vì luật chỉ còn một bản và `apply` có sẵn từng dòng hàng.
2. **CR3 vẫn phải sửa nhiều chỗ** vì nó đổi một giả định, từ "một đơn có một mã" thành "nhiều mã". Giả định đó nằm ở lệnh, tính giá,
   `Order`, database và báo cáo. Open/Closed chỉ làm rẻ việc thêm một loại mã.
3. **State bị gỡ, Strategy được giữ** vì mỗi cách giao có hành vi riêng (tính phí, xử lý `FREESHIP`), còn các trạng thái đơn chỉ khác nhau
   ở chỗ được đi tiếp tới đâu. Khác nhau về hành vi thì dùng class, khác nhau về dữ liệu thì dùng bảng.
4. **Không nên là người nghe sự kiện** khi việc đó hỏng mà đơn vẫn báo `OK` là không chấp nhận được: thu tiền, lưu đơn, trừ kho. Email, SMS
   và điểm thưởng thì được. Điểm thưởng ở ranh giới: hỏng thì phải cộng bù bằng tay.
5. **Nếu dừng ở CR2:**
   - Đáng làm: NT1, S1, và F1, F4 vì chữa lỗi có sẵn.
   - Tùy: S2 và P1, vì chưa chắc còn loại mã nữa.
   - Chưa cần: S5, S4, P2, F3 (chờ CR4), và các plan chữa nỗi đau từ CR3 trở đi. Chúng không sai, chỉ là chưa có nỗi đau.
