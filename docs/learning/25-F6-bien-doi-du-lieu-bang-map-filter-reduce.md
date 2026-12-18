# F6. Biến đổi dữ liệu bằng map/filter/reduce

> **Plan:** [25-F6-bien-doi-du-lieu-bang-map-filter-reduce](../plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md) · **Nhóm:** OOP và FP

**Nhớ một câu:** mô tả kết quả bạn muốn, thay vì tả từng bước sửa biến để ra nó.

## 1. Vấn đề

Báo cáo mã giảm giá ở bản code đầu tiên:

```java
List<String[]> rows = orderRepository.discountsByCoupon();
StringBuilder sb = new StringBuilder();
for (int i = 0; i < rows.size(); i++) {
    if (i > 0) {
        sb.append("\n");
    }
    sb.append(rows.get(i)[0])
            .append(" uses=").append(rows.get(i)[1])
            .append(" discount=").append(rows.get(i)[2]);
}
return sb.toString();
```

Hai chỗ khó:

- `rows.get(i)[2]` là gì? Phải đi tìm comment ở file khác mới biết.
- Tám dòng chỉ để nói "mỗi phần tử một dòng". Người đọc phải chạy vòng lặp trong đầu mới nhận ra điều đó.

## 2. Khái niệm chính

### Viết theo kiểu mô tả (declarative)

- **Là gì:** nói **muốn gì**, không nói từng bước làm. Trái với nó là kiểu mệnh lệnh (imperative): tạo biến, lặp, sửa
  biến.
- **Ví dụ:** "cho tôi ly cà phê sữa" so với "lấy ly, đổ cà phê, thêm sữa, khuấy".

### `filter` (lọc)

- **Là gì:** giữ lại những phần tử thỏa điều kiện. `[1, 2, 3, 4]` lọc số chẵn ra `[2, 4]`.

### `map` (biến đổi)

- **Là gì:** đổi từng phần tử thành thứ khác, số lượng giữ nguyên. `[1, 2, 3]` nhân đôi ra `[2, 4, 6]`.
- **Dễ nhầm với:** `Map` trong Java, là bảng tra khóa và giá trị. Trùng tên, không liên quan.

### `reduce` (gộp)

- **Là gì:** gộp cả danh sách thành một kết quả. `[1, 2, 3]` cộng lại ra `6`. `sum`, `joining`, `groupingBy` đều là các
  dạng gộp có sẵn tên.

### Stream

- **Là gì:** cách Java nối các phép trên thành một chuỗi:

```java
orders.stream()
        .filter(order -> order.status() != OrderStatus.CANCELLED)
        .map(order -> order.customer())
        .toList();
```

### SQL cũng là kiểu mô tả

| SQL | Stream |
| --- | --- |
| `WHERE` | `filter` |
| `SELECT` cột | `map` |
| `GROUP BY` | `groupingBy` |
| `SUM` | `reduce` |

## 3. Áp dụng trong dự án

Số liệu có tên, thay cho mảng `String[]`: `Revenue`, `ProductSales`, `CouponReport` trong `model/`. Phần in ở
`service/ReportService.java`:

```java
public String discounts() {
    return lines(reportQueries.discountsByCoupon(),
            usage -> usage.code().value() + " uses=" + usage.uses() + " discount=" + usage.discount().amount());
}

private static <T> String lines(List<T> items, Function<T, String> toLine) {
    return items.stream().map(toLine).collect(Collectors.joining("\n"));
}
```

Quay lại tình huống ở mục 1: `rows.get(i)[2]` thành `usage.discount()`, và "mỗi phần tử một dòng" là đúng một dòng code.

Phần **tính** số liệu vẫn để SQL làm, vì dữ liệu nằm ở database. Chuyển sang stream thì phải đọc mọi đơn vào bộ nhớ chỉ
để lấy ra vài dòng.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Vòng lặp (kiểu mệnh lệnh) | Rõ khi bước sau cần kết quả bước trước | Top sản phẩm: 20 dòng, dễ sai lúc cắt danh sách |
| Stream (FP) | Top sản phẩm: 11 dòng | Áp lần lượt nhiều mã: 13 dòng, trong khi vòng lặp 10 dòng |
| SQL | Chỉ đọc đúng số dòng cần | Luật nằm trong SQL, phải có database mới test được |

**Chọn cách nào là tùy chỗ:** SQL tính số liệu, stream đổi thành chữ, vòng lặp giữ ở phần tính giá và đặt hàng. Câu hỏi
quyết định: dữ liệu đang ở đâu, và bước sau có cần kết quả bước trước không? Chi tiết ở
[ADR 07](../adr/07-F6-sql-tinh-so-lieu-stream-doi-thanh-chu.md).

## 5. Khi nào dùng, khi nào không

- **Dùng stream khi:** dữ liệu đã ở trong bộ nhớ, và việc cần làm là lọc, đổi, gom.
- **Dùng SQL khi:** dữ liệu ở database và chỉ cần vài con số.
- **Giữ vòng lặp khi:** bước sau phụ thuộc bước trước, hoặc mỗi vòng có ghi database.
- **Bẫy:**
    - Ghi database hay gọi mạng bên trong `map`. Người đọc không ngờ một phép biến đổi lại có tác dụng phụ.
    - Stream bớt lỗi kỹ thuật, không bớt lỗi nghiệp vụ. Quên lọc đơn đã hủy thì vẫn ra số sai.
    - Java và database xếp chữ khác nhau (`SKU-B` và `SKUA` đổi chỗ), nên chuyển từ SQL sang stream có thể đổi thứ tự.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số chỗ dùng `long[]`, `String[]` cho số liệu | 3 | 0 |
| Vòng lặp nối chuỗi trong `ReportService` | 2 | 0 |

Đặt tên cho số liệu có lợi hơn là đổi vòng lặp thành stream.

**Còn mở:** `CouponUsage` (đếm lượt dùng) và `CouponReport` (số liệu báo cáo) có tên gần nhau, người mới dễ nhầm.

## 7. Tự kiểm tra

**Câu 1.** Có danh sách đơn trong bộ nhớ. Muốn tổng tiền của các đơn chưa hủy. Cần những phép nào?

<details>
<summary>Đáp án</summary>

`filter` bỏ đơn đã hủy, `map` lấy tổng tiền của từng đơn, rồi gộp bằng phép cộng.

</details>

**Câu 2.** Tính số dư sau từng giao dịch, mỗi số dư dựa vào số dư trước đó. Stream hay vòng lặp?

<details>
<summary>Đáp án</summary>

Vòng lặp. Bước sau cần kết quả bước trước, ép vào `reduce` sẽ dài và khó đọc hơn.

</details>

**Câu 3.** `orders.stream().map(order -> { repository.save(order); return order.id(); })` có gì không ổn?

<details>
<summary>Đáp án</summary>

`map` đang ghi database. Nếu không có bước lấy kết quả ở cuối thì nó còn không chạy dòng nào, vì stream chỉ chạy khi có
người cần kết quả.

</details>
