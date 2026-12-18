# Nhật ký đau

Mỗi CR làm trên nhánh `naive-cr`. Sau giai đoạn 2, làm lại đúng CR đó trên nhánh `refactor` và điền phần "sau" (sau
dấu `→`).

Thời gian không phải chỉ số chính. Quan trọng là việc sửa có dễ không: phải sửa bao nhiêu file, bao nhiêu chỗ, có dễ
sót không.

Cách đếm "số chỗ phải sửa": mỗi hàm, field, constructor hoặc dòng `import` bị đổi trong code tự viết là 1 chỗ. File mới
cũng tính. File của SDK bên thứ ba không tính.

## Bảng tổng hợp

| CR                                                        | Số file (thô → sau)                          | Số chỗ phải sửa (thô → sau) | Bug / rủi ro (thô → sau)                                                                      | Smell nhận ra                                                                                                   |
|-----------------------------------------------------------|----------------------------------------------|-----------------------------|-----------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------|
| [CR1](cr/01-CR1-them-ma-freeship-va-buy2get1.md)          | 3: 2 code + 1 test → 5: 3 code (2 class mới) + 2 test | 6 → 1 | 1 bug: `cart show` lệch `checkout` → 0 bug; quên đăng ký loại mới thì `coupon add` báo lỗi ngay                                                         | Shotgun Surgery, Duplicated Code, Switch Statements, Primitive Obsession                                        |
| [CR2](cr/02-CR2-dong-bo-luat-ma-cart-show-va-checkout.md) | 3: 2 code + 1 test → 6: 4 code + 1 test + 1 golden | 5 → 12 (trả một lần) | 0 bug; luật áp mã vẫn 2 bản → 0 bug; luật áp mã còn 1 bản | Duplicated Code, Shotgun Surgery, Inappropriate Intimacy                                                        |
| [CR3](cr/03-CR3-ap-hai-ma-cung-luc.md)                    | 6: 4 code + 1 migration + 1 test → 29: 18 code + 1 migration + 10 test | 16 (40 đoạn diff) → 50 đoạn diff | 0 bug; giữa chừng 6 tính năng cũ hỏng; luật áp mã 4 bản → 0 bug; luật áp mã 1 bản | Shotgun Surgery, Duplicated Code, Long Method, Primitive Obsession                                              |
| [CR4](cr/04-CR4-unit-test-tinh-gia-khong-can-database.md) | 2: 1 code + 1 test mới → 7: 0 code + 7 test mới | 3 → 7 (0 trong code chính) | 0 bug; `checkout` vẫn chưa có unit test → 0 bug; `checkout` có unit test; bản in-memory có thể lệch bản JDBC | Hidden Dependency, Inappropriate Intimacy, Refused Bequest, Primitive Obsession                                 |
| [CR5](cr/05-CR5-them-cong-thanh-toan-quickpay.md)         | 4: 3 code + 1 test (không tính 2 file SDK) → 8: 4 sửa + 1 mới + 3 test | 6 → 12 đoạn diff | 0 bug; tên cổng gõ sai thì lặng lẽ đi qua FakePay → 0 bug; tên cổng sai thì báo lỗi | Alternative Classes with Different Interfaces, Divergent Change, Switch Statements, Primitive Obsession         |
| [CR6](cr/06-CR6-gui-sms-va-cong-diem-thuong.md)           | 9: 3 sửa + 4 mới + 1 migration + 1 test → 15: 8 sửa + 4 mới + 1 migration + 2 test (gồm cả phần SMS của CR7, CR8) | 16 → 16 đoạn diff | 0 bug; đơn và điểm không cùng transaction; email / SMS lỗi là mất → 1 bug test bắt được; không sửa `checkout`; vẫn không có transaction | Shotgun Surgery, Divergent Change, Duplicated Code, Long Method                                                 |
| [CR7](cr/07-CR7-huy-don-va-hoan-tien.md)                  | 10: 8 sửa + 1 migration + 1 test → 20: 13 sửa + 7 test (chưa có điểm, SMS) | 22 → 23 đoạn diff | 1 bug cũ lộ ra: `ship` / `complete` không kiểm tra trạng thái; không có transaction → 0 bug mới; luật nằm trong từng trạng thái; vẫn không có transaction | Shotgun Surgery, Duplicated Code, Primitive Obsession, Switch Statements, Long Parameter List, Divergent Change |
| [CR8](cr/08-CR8-log-retry-va-cache.md)                    | 9: 7 sửa + 1 mới + 1 test → 13: 3 sửa + 7 mới + 3 test (chưa có SMS, hoàn tiền) | 35 → 11 đoạn diff | 0 bug; retry và log lặp ở 2–3 class; cache sai nếu bảng bị sửa ngoài `ProductRepository` → 0 bug; phải bọc đúng thứ tự | Shotgun Surgery, Duplicated Code, Divergent Change, Primitive Obsession, Temporary Field                        |
| [CR9](cr/09-CR9-xuat-du-lieu-json.md)                     | 4: 3 sửa + 1 test → 6: 2 sửa + 1 mới + 3 test | 8 → 4 đoạn diff | 0 bug; khung duyệt đơn 2 bản; JSON viết tay → 0 bug; khung hết bị chép; truy vấn 1 + 2N | Duplicated Code, Divergent Change, Primitive Obsession                                                          |
| [CR10](cr/10-CR10-nhieu-phuong-thuc-giao-hang.md)         | 11: 7 sửa + 1 mới + 1 migration + 2 test → 18: 8 sửa + 3 mới + 1 migration + 6 test | 21 → 27 đoạn diff (bản thô 31) | 1 bug gõ tay (mất key `"shipping"`), test bắt được; 8 unit test CR4 hỏng nếu quên class giả → 0 bug; mỗi cách giao một class | Shotgun Surgery, Duplicated Code, Switch Statements, Long Parameter List, Refused Bequest                       |
| [CR11](cr/11-CR11-chuoi-kiem-tra-truoc-checkout.md)       | 10: 8 sửa + 1 migration + 1 test → 21: 8 sửa + 9 mới + 1 migration + 3 test | 24 (17 đoạn diff) → 34 đoạn diff, 0 trong `OrderService` | 0 bug; thứ tự luật viết cứng trong `checkout`; cờ bảo trì nằm trong `OrderService` → 0 bug; thứ tự nằm trong một danh sách ở `Main` | Shotgun Surgery, Duplicated Code, Long Method, Divergent Change                                                 |
| [CR12](cr/12-CR12-rest-api.md)                            | 5: 2 sửa + 2 mới + 1 test mới → 5: 1 sửa + 2 mới + 2 test | 11 → 10, đều trong `Main` | 0 bug; phần "keo" 2 bản; lỗi là chuỗi; khoá chung làm mọi lệnh tuần tự → 0 bug; service không đổi; vẫn khóa chung | Duplicated Code, Switch Statements, Primitive Obsession, Large Class                                            |
| [CR13](cr/13-CR13-doi-gia-hang-loat-va-hoan-tac.md)       | 5: 3 sửa + 1 mới + 1 test → 14: 8 sửa + 3 mới + 3 test | 9 → 16 đoạn diff | 0 bug; undo chỉ biết giá; lịch sử nằm trong bộ nhớ → 0 bug; lịch sử không biết loại thao tác; vẫn nằm trong bộ nhớ | Duplicated Code, Switch Statements, Large Class, Long Parameter List                                            |
| [CR14](cr/14-CR14-flash-sale.md), chỉ làm trên `refactor` | 16: 4 sửa + 5 mới + 1 migration + 6 test, sau khi dọn đường 4 sửa + 2 mới | 12 đoạn diff, 0 trong luật tính giá | 0 bug; mỗi dòng trong giỏ thêm một câu truy vấn | Duplicated Code (hai bản dựng dòng hàng, đã gộp) |

## Tổng kết bản thô (13 CR)

| Chỉ số               | Giá trị                                              |
|----------------------|------------------------------------------------------|
| Tổng số chỗ phải sửa | 182                                                  |
| Trung bình mỗi CR    | 14 chỗ                                               |
| CR nặng nhất         | CR8 35, CR11 24, CR7 22, CR10 21, CR3 và CR6 cùng 16 |
| CR nhẹ nhất          | CR4 3, CR2 5, CR1 và CR5 cùng 6                      |
| Bug                  | 3 (CR1, CR7, CR10), cả 3 đều do test bắt được        |
| Số test              | 31 → 167                                             |

Số chỗ phải sửa tăng dần theo thời gian: 5 CR đầu tổng 36 chỗ (trung bình 7), 8 CR sau tổng 146 chỗ (trung bình 18). Mỗi
CR để lại thêm một
bản sao, một nhánh `if` hoặc một luật phải tự nhớ, và CR sau phải trả cho những thứ đó.

### Smell gặp nhiều nhất

| Smell                                         | Số CR | Gặp ở                                                     |
|-----------------------------------------------|-------|-----------------------------------------------------------|
| Duplicated Code                               | 11    | CR1, CR2, CR3, CR6, CR7, CR8, CR9, CR10, CR11, CR12, CR13 |
| Shotgun Surgery                               | 8     | CR1, CR2, CR3, CR6, CR7, CR8, CR10, CR11                  |
| Primitive Obsession                           | 8     | CR1, CR3, CR4, CR5, CR7, CR8, CR9, CR12                   |
| Switch Statements                             | 6     | CR1, CR5, CR7, CR10, CR12, CR13                           |
| Divergent Change                              | 6     | CR5, CR6, CR7, CR8, CR9, CR11                             |
| Long Method                                   | 3     | CR3, CR6, CR11                                            |
| Long Parameter List                           | 3     | CR7, CR10, CR13                                           |
| Refused Bequest                               | 2     | CR4, CR10                                                 |
| Inappropriate Intimacy                        | 2     | CR2, CR4                                                  |
| Large Class                                   | 2     | CR12, CR13                                                |
| Hidden Dependency                             | 1     | CR4                                                       |
| Alternative Classes with Different Interfaces | 1     | CR5                                                       |
| Temporary Field                               | 1     | CR8                                                       |

### Những luật phải tự nhớ

Không có gì trong code ép các luật này. Quên một luật thì không có lỗi biên dịch, chỉ test mới bắt được.

| Khi làm việc này                                 | Phải nhớ làm thêm                                                                       | Từ CR     |
|--------------------------------------------------|-----------------------------------------------------------------------------------------|-----------|
| Đổi luật áp mã giảm giá                          | Sửa cả bản trong `cart show` lẫn bản trong `checkout`, cho cả mã thứ nhất và mã thứ hai | CR2, CR3  |
| Thêm cổng thanh toán                             | Thêm nhánh `if` theo tên cổng ở cả `pay` lẫn `refund`                                   | CR5, CR7  |
| Thêm bước vào `checkout`                         | Viết bước ngược lại trong `cancelOrder`, giữ đúng thứ tự lưu đơn → điểm → thông báo     | CR6, CR7  |
| Thêm truy vấn đọc đơn hàng                       | Lọc `status <> 'CANCELLED'` (đã có 6 truy vấn như vậy)                                  | CR7, CR11 |
| Thêm field vào `Order`                           | Sửa 3 chỗ tạo `Order`: `checkout`, `findById`, `findAll`                                | CR7, CR10 |
| Thêm hàm ghi vào `ProductRepository`             | Xoá cache (đã có 5 hàm ghi như vậy)                                                     | CR8, CR13 |
| Thêm hàm đọc danh sách vào `ProductRepository`   | Tăng bộ đếm truy vấn                                                                    | CR8, CR13 |
| `showCart` gọi thêm một hàm của `CartRepository` | Viết lại hàm đó trong class giả của `CartServicePricingTest`                            | CR10      |
| Đổi định dạng CSV / JSON                         | Sửa mọi test so nguyên chuỗi; báo cho bên đang đọc file                                 | CR9, CR10 |
| Thêm luật kiểm tra trước khi thanh toán          | Chèn lời gọi vào đúng vị trí trong thân `checkout`                                      | CR11      |
| Thêm lệnh mới                                    | Viết phần đọc tham số và ánh xạ lỗi ở cả `ShopController` lẫn `ApiServer`               | CR12      |

## Chi tiết từng CR

Mỗi CR một file trong [`cr/`](cr/): yêu cầu, phân tích, giải pháp đề xuất, chỗ phải sửa, kết quả trên bản thô và bảng
"Sau refactor" để điền ở giai đoạn 2.

- [CR1 — Thêm mã FREESHIP và BUY2GET1](cr/01-CR1-them-ma-freeship-va-buy2get1.md)
- [CR2 — Đồng bộ luật áp mã giữa `cart show` và `checkout`](cr/02-CR2-dong-bo-luat-ma-cart-show-va-checkout.md)
- [CR3 — Áp hai mã cùng lúc](cr/03-CR3-ap-hai-ma-cung-luc.md)
- [CR4 — Unit test cho phần tính giá, không cần database](cr/04-CR4-unit-test-tinh-gia-khong-can-database.md)
- [CR5 — Thêm cổng thanh toán QuickPay](cr/05-CR5-them-cong-thanh-toan-quickpay.md)
- [CR6 — Gửi SMS và cộng điểm thưởng sau checkout](cr/06-CR6-gui-sms-va-cong-diem-thuong.md)
- [CR7 — Huỷ đơn và hoàn tiền](cr/07-CR7-huy-don-va-hoan-tien.md)
- [CR8 — Log, retry và cache](cr/08-CR8-log-retry-va-cache.md)
- [CR9 — Xuất dữ liệu ra JSON](cr/09-CR9-xuat-du-lieu-json.md)
- [CR10 — Nhiều phương thức giao hàng](cr/10-CR10-nhieu-phuong-thuc-giao-hang.md)
- [CR11 — Chuỗi kiểm tra trước checkout](cr/11-CR11-chuoi-kiem-tra-truoc-checkout.md)
- [CR12 — REST API song song với dòng lệnh](cr/12-CR12-rest-api.md)
- [CR13 — Đổi giá hàng loạt và hoàn tác](cr/13-CR13-doi-gia-hang-loat-va-hoan-tac.md)