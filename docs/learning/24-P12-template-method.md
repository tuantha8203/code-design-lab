# P12. Template Method

> **Plan:** [24-P12-template-method](../plans/24-P12-template-method.md) · **Nhóm:** Design pattern

**Nhớ một câu:** lớp cha giữ thứ tự các bước, lớp con chỉ điền những bước khác nhau.

## 1. Vấn đề

Đã xuất được đơn hàng ra CSV, giờ cần thêm JSON. Bản code đầu tiên chép cả hàm rồi sửa phần ghi chữ:

```java
public String exportCsv() {
    StringBuilder sb = new StringBuilder("order_id,date,...");   // mở đầu
    for (Order order : orders) { sb.append("\n")... }            // từng đơn
    return sb.toString();
}
public String exportJson() {
    StringBuilder sb = new StringBuilder("[");                   // mở đầu
    for (int i = 0; i < orders.size(); i++) { ... }              // từng đơn
    // kết thúc bằng "]"
}
```

Hai hàm cùng một khung: mở đầu, viết từng đơn, kết thúc. Thêm định dạng thứ ba là chép khung lần nữa.

## 2. Khái niệm chính

### Template Method (hàm khuôn mẫu)

- **Là gì:** lớp cha viết các bước theo thứ tự trong một hàm `final`, và để trống vài bước thành hàm `abstract`. Lớp con
  chỉ điền các bước trống.
- **Ví dụ:** mẫu đơn xin việc in sẵn. Thứ tự các mục đã cố định, bạn chỉ điền vào chỗ trống.
- **Trong code:**

```java
abstract class Exporter {
    final String export(List<Order> orders) {            // khung, lớp con không sửa được
        StringBuilder sb = new StringBuilder(header());
        for (int i = 0; i < orders.size(); i++) {
            sb.append(beforeRow(i)).append(row(orders.get(i)));
        }
        return sb.append(footer()).toString();
    }
    abstract String header();                            // chỗ trống
    abstract String beforeRow(int index);
    abstract String row(Order order);
    abstract String footer();
}
```

### Kế thừa và composition

- **Kế thừa** (`extends`): phần thay đổi nằm trong lớp con. Chọn lúc tạo object, sau đó không đổi được.
- **Composition** (ghép object): class giữ khung **nhận** một object lo phần thay đổi. Đưa object khác vào là đổi được,
  kể cả lúc đang chạy.
- **Liên hệ:** viết khung theo composition thì chính là [Strategy](15-P7-strategy.md).

### Khung chung thật và khung giống tình cờ

- **Là gì:** hai đoạn code trông giống nhau chưa chắc có chung khung.
- **Cách thử:** xem ca danh sách rỗng. CSV ra một dòng tiêu đề, JSON ra `[]`. Tiêu đề CSV là một dòng như mọi dòng khác,
  còn `[` thì không.

## 3. Áp dụng trong dự án

**Phần xuất đơn hàng không dùng Template Method.** Ba cách được viết thử trong `ExportStylesTest`, và khung chung phải
có một bước gượng ép `beforeRow(index)`: CSV cần xuống dòng trước cả dòng đầu, JSON thì không cần gì trước phần tử đầu.

Code thật dùng một interface một hàm, và để thư viện lo việc nối:

```java
public interface OrderExporter {                     // service/OrderExporter.java
    String export(List<Order> orders);
}

// CsvExporter
Stream.concat(Stream.of(HEADER), orders.stream().map(CsvExporter::row)).collect(joining("\n"));
// JsonExporter
items.stream().map(toJson).collect(joining(",", "[", "]"));
```

Quay lại tình huống ở mục 1: khung chép đi chép lại biến mất, vì nó chỉ là "nối các dòng", mà `joining` đã làm sẵn.

**Chỗ dự án có dùng Template Method thật:** các bộ test hợp đồng. `PaymentGatewayContract` giữ các bước kiểm tra, lớp
con chỉ điền cách tạo cổng thanh toán. Xem [S3](17-S3-liskov-substitution.md).

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Template Method | Sửa khung một chỗ | Khung phải chiều từng định dạng; 49 dòng |
| Composition | Như trên, và đổi định dạng lúc chạy được | 51 dòng |
| **Interface một hàm và `joining`** | 15 dòng, mỗi định dạng một hàm | Không có khung chung để sửa một lần |

**Chọn cách này vì:** khung ở đây chỉ là nối chuỗi, thư viện đã có.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** thứ tự các bước cố định và có việc thật bên trong, ví dụ mở file, ghi dần, luôn đóng file kể cả khi
  lỗi.
- **Không nên dùng khi:** khung chỉ là một vòng lặp mà thư viện làm được trong một dòng.
- **Bẫy:** lớp cha có thêm `if` hoặc hàm chỉ để chiều một lớp con. Đó là dấu hiệu khung không chung thật.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Dòng đổi trong code cũ | +130 -13 | +12 -4 |
| Chỗ phải chạm khi thêm định dạng thứ ba | 3, và chép khung | 2 |
| Số file phải sửa hoặc thêm | 4 | 6 (3 file của test) |

**Còn mở:** đọc mọi đơn để xuất đang tốn 1 + 2N câu truy vấn cho N đơn.

## 7. Tự kiểm tra

**Câu 1.** Vì sao hàm khung nên là `final`?

<details>
<summary>Đáp án</summary>

Để lớp con không ghi đè được thứ tự các bước. Ghi đè được thì khung không còn bảo đảm điều gì.

</details>

**Câu 2.** Muốn người dùng đổi định dạng xuất trong lúc chương trình đang chạy. Template Method hay composition?

<details>
<summary>Đáp án</summary>

Composition. Chỉ cần đưa object định dạng khác vào. Với Template Method thì phải tạo hẳn một object của lớp con khác.

</details>

**Câu 3.** Lớp cha có dòng `if (this instanceof JsonExporter)`. Dấu hiệu này nói gì?

<details>
<summary>Đáp án</summary>

Khung không chung thật. Lớp cha đang phải biết về lớp con, ngược với ý của pattern.

</details>
