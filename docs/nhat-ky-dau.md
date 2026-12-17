# Nhật ký đau

Mỗi CR làm trên nhánh `naive-cr`. Sau giai đoạn 2, làm lại đúng CR đó trên nhánh `refactor` và
điền phần "sau" (sau dấu `→`).

Thời gian không phải chỉ số chính. Quan trọng là việc sửa có dễ không: phải sửa bao nhiêu file,
bao nhiêu chỗ, có dễ sót không.

## Bảng tổng hợp

| CR                                                        | Số file sửa / thêm (thô → sau)                    | Số chỗ phải sửa (thô → sau)            | Bug / rủi ro (thô → sau)                                    | Smell nhận ra                                                                                           |
|-----------------------------------------------------------|---------------------------------------------------|----------------------------------------|-------------------------------------------------------------|---------------------------------------------------------------------------------------------------------|
| [CR1](cr/01-CR1-them-ma-freeship-va-buy2get1.md)          | 2 file code + 1 test →                            | 6 →                                    | 1 (lệch `cart show` / `checkout`) →                         | Shotgun Surgery, Duplicated Code, Switch Statements, Primitive Obsession                                |
| [CR2](cr/02-CR2-dong-bo-luat-ma-cart-show-va-checkout.md) | 2 file code + 1 test →                            | 5 →                                    | 0 bug; luật vẫn 2 bản sao →                                 | Duplicated Code, Shotgun Surgery, Inappropriate Intimacy                                                |
| [CR3](cr/03-CR3-ap-hai-ma-cung-luc.md)                    | 4 file code + 1 migration + 1 test →              | 16 →                                   | 0 bug; giữa chừng 6 tính năng cũ hỏng; luật giờ 4 bản sao → | Shotgun Surgery, Duplicated Code, Long Method, Primitive Obsession                                      |
| [CR4](cr/04-CR4-unit-test-tinh-gia-khong-can-database.md) | 1 file code + 1 test mới →                        | 3 (+ 5 class giả, ~90 dòng chuẩn bị) → | 0 bug; checkout không có unit test →                        | Hidden Dependency, Inappropriate Intimacy, Refused Bequest, Primitive Obsession                         |
| [CR5](cr/05-CR5-them-cong-thanh-toan-quickpay.md)         | 3 file code + 2 file SDK + 1 test →               | 6 →                                    | 0 bug; tên cổng sai lặng lẽ đi qua FakePay →                | Alternative Classes with Different Interfaces, Divergent Change, Switch Statements, Primitive Obsession |
| [CR6](cr/06-CR6-gui-sms-va-cong-diem-thuong.md)           | 3 file code + 4 file mới + 1 migration + 1 test → | 11 →                                   | 0 bug; đơn và điểm không cùng transaction →                 | Divergent Change, Long Method, Long Parameter List, Duplicated Code, Shotgun Surgery                    |
| [CR7](cr/07-CR7-huy-don-va-hoan-tien.md)                  | 8 file code + 1 migration + 1 test →              | 21 →                                   | 1 bug cũ lộ ra (đã sửa); không có transaction →             | Shotgun Surgery, Primitive Obsession, Duplicated Code, Switch Statements, Divergent Change              |
| [CR8](cr/08-CR8-log-retry-va-cache.md)                    | 7 file code + 1 file mới + 1 test →               | 33 →                                   | 0 bug; retry và log lặp ở 2–3 class →                       | Duplicated Code, Divergent Change, Shotgun Surgery, Primitive Obsession, Temporary Field                |
| [CR9](cr/09-CR9-xuat-du-lieu-json.md)                     | 3 file code + 1 test →                            | 7 →                                    | 0 bug; đổi định dạng CSV làm hỏng 1 test cũ →               | Duplicated Code, Divergent Change, Primitive Obsession                                                  |
| [CR10](cr/10-CR10-nhieu-phuong-thuc-giao-hang.md)         | 7 file code + 2 file mới + 2 test →               | 19 →                                   | 1 bug khi sửa JSON (test bắt được); 8 unit test CR4 hỏng →  | Switch Statements, Shotgun Surgery, Long Parameter List, Duplicated Code, Refused Bequest               |
| [CR11](cr/11-CR11-chuoi-kiem-tra-truoc-checkout.md)       | 8 file code + 1 migration + 1 test →              | 23 →                                   | 0 bug; `checkout` lên 151 dòng →                            | Long Method, Divergent Change, Shotgun Surgery, Duplicated Code                                         |
| [CR12](cr/12-CR12-rest-api.md)                            | 2 file code + 2 file mới + 1 test mới →           | 7 →                                    | 0 bug; keo dòng lệnh / API 2 bản →                          | Duplicated Code, Primitive Obsession, Switch Statements, Large Class                                    |
| [CR13](cr/13-CR13-doi-gia-hang-loat-va-hoan-tac.md)       | 3 file code + 1 file mới + 1 test →               | 6 →                                    | 0 bug; undo chỉ biết giá →                                  | Large Class, Long Parameter List, Duplicated Code, Switch Statements                                    |

## Tổng kết bản thô (13 CR)

| Chỉ số                             | Giá trị                                                                                                                                                       |
|------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Tổng số chỗ phải sửa trong code cũ | 163                                                                                                                                                           |
| CR tốn nhiều chỗ nhất              | CR8 (33), CR11 (23), CR7 (21), CR10 (19), CR3 (16)                                                                                                            |
| Bug                                | 3: CR1 lệch `cart show` / `checkout`; CR7 bug cũ `ship` / `complete` không kiểm tra trạng thái; CR10 gõ tay làm mất key JSON (test bắt được trước khi commit) |
| Số test                            | 31 → 167                                                                                                                                                      |

**Smell xuất hiện nhiều nhất** (số CR có smell đó, trên 13):

| Smell                                                                             | Số CR      |
|-----------------------------------------------------------------------------------|------------|
| Duplicated Code                                                                   | 11         |
| Shotgun Surgery                                                                   | 8          |
| Primitive Obsession                                                               | 8          |
| Switch Statements                                                                 | 6          |
| Divergent Change                                                                  | 6          |
| Long Method, Long Parameter List                                                  | 3 mỗi loại |
| Refused Bequest, Inappropriate Intimacy, Large Class                              | 2 mỗi loại |
| Hidden Dependency, Alternative Classes with Different Interfaces, Temporary Field | 1 mỗi loại |

**Những thứ code bản thô bắt người viết phải tự nhớ:**

- Luật mã giảm giá có 2 bản (`cart show`, `checkout`) từ CR1 đến cuối.
- 6 truy vấn phải tự lọc `status <> 'CANCELLED'` (CR7, CR11).
- 5 hàm ghi của `ProductRepository` phải tự xoá cache (CR8, CR11, CR13).
- 3 nơi phải biết ý nghĩa các vị trí của `long[]` trả về từ `showCart` (CR12).
- `cancelOrder` phải đảo ngược đúng mọi việc `checkout` làm (CR7).
- Class giả trong unit test CR4 phải theo mọi hàm mới của repository mà `showCart` gọi (CR10).

## Chi tiết từng CR

Mỗi CR một file trong [`cr/`](cr/): yêu cầu, giải pháp tự nghĩ trước khi code, những gì bỏ sót,
chỗ phải sửa, kết quả trên bản thô và sau refactor.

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