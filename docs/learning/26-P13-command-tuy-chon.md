# Learning — P13. Command (tùy chọn)

> **Plan:** [../plans/26-P13-command-tuy-chon.md](../plans/26-P13-command-tuy-chon.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Đóng gói một thao tác thành object để lưu, xếp hàng, hoặc hoàn tác.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Vấn đề:** một lời gọi hàm chạy xong là mất dấu. Không biết "vừa làm gì" thì không hoàn tác được. Và khi mọi lệnh nằm trong một
  chuỗi `if`, class chứa nó phải biết mọi service.
- **Nó là gì:** biến một thao tác thành một object. Đã là object thì cất đi được, xếp hàng được, chạy lại được, và biết cách tự đảo ngược.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một loại thao tác có undo mà không sửa phần lịch sử; thêm một lệnh mà không sửa chuỗi `if`.
- **Hoàn tác cần nhớ, không cần tính:** 99.999 giảm 10% còn 89.999, chia lại cho 0,9 không ra 99.999. Phải lưu giá cũ.
- **Bẫy khi dùng quá đà:** dựng `interface Command` trong khi chỉ có một loại thao tác cần undo; mỗi lệnh một class cho những lệnh chỉ có
  một dòng.

**Vì sao thao tác mới phải xóa danh sách redo?** Vì redo ghi lại trạng thái "sau" của một bước đã tính từ lịch sử cũ. Ví dụ giá 150.000, đặt
thành 120.000, undo, rồi đặt thành 100.000. Nếu còn redo được thì giá nhảy về 120.000, ghi đè lên việc vừa làm, và lần undo kế tiếp đưa về
150.000 chứ không phải 100.000, là giá ngay trước đó. Undo không còn nghĩa là "về lại lúc nãy". Xóa redo giữ cho lịch sử luôn là một đường thẳng.

## So sánh ba cách lưu "vừa làm gì"

Ở `UndoStylesTest`, cùng kịch bản undo, redo, rồi thêm yêu cầu "undo cả `product limit`".

| | Record giá trước và sau | `interface Command` | Record giữ hai hàm |
| --- | --- | --- | --- |
| Số dòng khi chỉ có đổi giá | 21 | 39 | 24 |
| Thêm undo cho `product limit` | Sửa `record` và cả 3 hàm của lịch sử | 1 class, 18 dòng | 1 hàm, 3 dòng |
| Lịch sử biết về giá | Có | Không | Không |
| Lưu được vào database | Được | Được, nếu class cho đọc field | Không |

**Chọn record giữ hai hàm.** Vẫn là Command: thao tác thành object, cất đi được, tự biết cách đảo ngược. Chỉ bỏ phần khung class.

**Khi nào đổi ý:** lịch sử phải sống qua lần khởi động lại, hoặc phải cho admin xem đã đổi từ giá nào sang giá nào. Khi đó cần dữ liệu,
không phải hàm.

## Trước và sau

Cột CR13 so với bản thô ở nhánh `naive-cr`; hai dòng về `ShopController` so với ngay trước plan này.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR13 | 5 | 14 (3 file của test) |
| Bug sinh ra khi làm CR13 | 0 | 0 |
| Tham số của `ShopController` | 13 | 1 |
| Dòng đổi trong `ShopController` khi thêm nhóm lệnh `price` | +40 -1 (bản thô) | 0 |
| Thời gian làm CR13 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Pattern là ý tưởng, không phải hình dạng class.** Hai `Runnable` trong một `record` cũng là Command.
- **Nhớ, đừng tính ngược.** Hàm undo giữ bản đồ giá cũ, nên làm tròn không làm mất gì.
- **Chuỗi `if` dài là vì một class biết mọi thứ.** Tách theo nhóm lệnh thì mỗi nhóm chỉ cầm một tới bốn thứ nó cần. Bên trong nhóm vẫn là
  `if`, và như vậy là đủ.
- **Nhiều file hơn không có nghĩa là khó hơn.** Phần lớn số file tăng thêm là do hai hàm mới của `ProductRepository` phải có ở mọi lớp bọc.
  Đó là cái giá của Decorator, đổi lại compiler nhắc từng chỗ.
- **Việc gác lại phải được ghi ra.** Key `"shippingMethod"` của CR10 bị quên ở P12 vì không ghi ở đâu cả.

## Câu hỏi còn mở

- Đổi giá bằng SQL tay rồi bấm undo thì giá đó bị ghi đè bằng giá cũ trong lịch sử.
- Lịch sử không có giới hạn độ dài.
- `UndoHistory` mới chỉ có `PriceService` dùng. Có thừa không thì xem ở plan Z1.
