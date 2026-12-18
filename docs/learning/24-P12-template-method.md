# Learning — P12. Template Method

> **Plan:** [../plans/24-P12-template-method.md](../plans/24-P12-template-method.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Lớp cha cố định khung các bước, lớp con điền những bước khác nhau.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Vấn đề:** CSV và JSON cùng đi qua các bước "mở đầu, viết từng đơn, kết thúc", chỉ khác cách viết. Chép cả hàm để đổi định dạng thì
  khung có bao nhiêu định dạng là bấy nhiêu bản; sửa khung phải sửa mọi bản.
- **Nó là gì:** lớp cha viết khung một lần trong một hàm `final`, và để trống các bước khác nhau thành hàm `abstract`. Lớp con chỉ điền
  các bước đó. Lớp cha gọi xuống lớp con, chứ lớp con không tự chạy khung.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một định dạng có cùng khung, và sửa khung cho mọi định dạng một lúc.
- **Cách kia, composition:** class giữ khung nhận một object biết viết từng phần. Vẫn là "khung cố định, phần thay đổi để riêng", nhưng
  hai bên là hai object rời nhau, không buộc nhau bằng `extends`.
- **Bẫy khi dùng quá đà:** ép các định dạng không giống nhau vào một khung, rồi thêm ngoại lệ vào lớp cha cho từng lớp con. Hoặc dựng
  lớp cha cho một khung mà `Collectors.joining` làm được trong một dòng.

**Muốn đổi định dạng lúc chương trình đang chạy thì cách nào làm được?** Composition (Strategy): class giữ khung chỉ cần nhận một object
định dạng khác. Template Method thì khó, vì phần thay đổi nằm trong chính class của object, mà class của một object đã tạo thì không đổi
được; phải tạo hẳn object khác. Kế thừa chốt lựa chọn lúc tạo object, composition thì chọn lúc nào cũng được.

## So sánh ba cách

Ở `ExportStylesTest`, cùng kết quả cho không đơn, một đơn và hai đơn.

| | Template Method | Composition | Interface một hàm |
| --- | --- | --- | --- |
| Số dòng cho CSV + JSON | 49 | 51 | 15 |
| Thêm một định dạng | 1 class, 4 hàm | 1 class, 4 hàm | 1 class, 1 hàm |
| Đổi định dạng lúc đang chạy | Phải tạo object khác | Được | Được |
| Sửa khung cho mọi định dạng | 1 chỗ | 1 chỗ | Từng class |

**Chọn interface một hàm.** Khung chỉ là vòng lặp nối chuỗi, `Collectors.joining` đã làm sẵn. Hai cách đầu phải có bước
`beforeRow(index)` vì CSV cần `\n` trước cả dòng đầu còn JSON thì không cần gì trước phần tử đầu: khung đang chiều theo từng định dạng.

**Khi nào đổi ý:** khung có việc thật bên trong, ví dụ mở file, ghi dần từng đơn, đóng file kể cả lúc lỗi. Khi đó viết khung một lần,
theo composition.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR9 | 4 | 6 (3 file của test) |
| Dòng đổi trong code cũ | +130 -13 | +12 -4 |
| Chỗ phải chạm khi thêm định dạng thứ ba | 3, và chép khung | 2 |
| Bug sinh ra khi làm CR9 | 0 | 0 |
| Thời gian làm CR9 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Hai đoạn code trông giống nhau chưa chắc có chung khung.** Trường hợp danh sách rỗng là chỗ dễ lộ ra nhất.
- **Học một pattern cũng là học lúc không dùng nó.** Viết thử ra rồi đếm thì dễ quyết định hơn là tranh luận.
- **Template Method có thật ở quanh đây:** các contract test (`PaymentGatewayContract`) là lớp cha giữ các bước kiểm tra, lớp con chỉ
  điền cách tạo object. Chỗ đó khung là thật nên kế thừa hợp lý.
- **Tách theo luật, không theo chủ đề.** "Báo cáo" và "xuất dữ liệu" nghe giống nhau, nhưng một bên bỏ đơn đã hủy, một bên giữ.

## Câu hỏi còn mở

- `findAll` chạy 1 + 2N câu truy vấn, mỗi câu một kết nối mới. Bản thô chỉ cần 3 câu.
- `ShopController` giờ có 13 tham số. (P13)
