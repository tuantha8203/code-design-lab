# P13. Command (tùy chọn)

> **Plan:** [26-P13-command-tuy-chon](../plans/26-P13-command-tuy-chon.md) · **Nhóm:** Design pattern

**Nhớ một câu:** biến "việc vừa làm" thành một object, để cất đi và làm ngược lại được.

## 1. Vấn đề

Admin giảm giá 10% cho mọi sản phẩm, rồi nhận ra mình nhầm. Giá đã ghi đè trong database, và chương trình không nhớ vừa
làm gì.

Thử tính ngược cũng không được:

```
99.999 giảm 10%     → 89.999   (đã làm tròn)
89.999 chia cho 0,9 → 99.998   (không phải 99.999)
```

Một chỗ khác cũng liên quan. `ShopController` có một chuỗi `if` cho mọi lệnh, nên phải cầm mọi service, tổng cộng 13
tham số. Thêm một lệnh là sửa cả chuỗi `if` lẫn constructor.

## 2. Khái niệm chính

### Command (thao tác thành object)

- **Là gì:** gói một thao tác thành một object. Đã là object thì cất đi, xếp hàng, chạy lại, hoặc đảo ngược được.
- **Ví dụ:** tờ phiếu gọi món. Phiếu cất lại được, đưa cho bếp khác được, và biết món nào để hủy.
- **Dễ nhầm với:** lời gọi hàm thường. Gọi hàm xong là mất dấu, không có gì để giữ lại.

### Undo và redo

- **Undo (hoàn tác):** làm ngược bước gần nhất. **Redo (làm lại):** làm lại bước vừa hoàn tác.
- **Cách giữ:** hai ngăn xếp. Undo thì chuyển bước từ ngăn này sang ngăn kia, redo thì chuyển ngược lại.

### Nhớ, đừng tính ngược

- **Là gì:** để hoàn tác thì cất lại giá trị cũ, không tính nó ra từ giá trị mới.
- **Vì sao:** phép tính có làm tròn thì không đi ngược được, như ví dụ ở mục 1.

### Vì sao thao tác mới phải xóa redo

- Giá 150.000, đặt thành 120.000, undo, rồi đặt thành 100.000. Nếu vẫn redo được thì giá nhảy về 120.000, ghi đè lên
  việc vừa làm. Xóa redo giữ cho lịch sử luôn là một đường thẳng.

## 3. Áp dụng trong dự án

`service/UndoHistory.java` giữ mỗi thao tác là một `Step` gồm hai hàm, làm và làm ngược (rút gọn):

```java
public record Step(String description, Runnable execute, Runnable undo) { }

public void run(Step step) {
    step.execute().run();
    undoStack.push(step);
    redoStack.clear();                       // thao tác mới thì bỏ redo
}
```

`PriceService` tạo ra `Step`, với giá cũ đã được nhớ sẵn:

```java
history.run(new UndoHistory.Step(description,
        () -> productRepository.updatePrices(after),
        () -> productRepository.updatePrices(before)));
```

Quay lại tình huống ở mục 1: `price undo` ghi lại đúng 99.999, vì nó nằm trong `before`. `UndoHistory` không biết gì về
giá, nên sau này hoàn tác việc khác cũng dùng được.

**Phần `ShopController`:** mỗi nhóm lệnh thành một object `CommandGroup`, tra theo từ đầu tiên trong một `Map`. Thêm
nhóm lệnh là thêm một class và một dòng trong `Main`.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| `record` giữ giá trước và giá sau | 21 dòng, lưu được vào database | Hoàn tác thêm việc khác thì phải sửa cả lịch sử |
| `interface Command` có `execute()` và `undo()` | Lịch sử không biết gì về giá | 39 dòng, mỗi việc một class |
| **`record` giữ hai hàm** | 24 dòng, thêm việc mới chỉ 3 dòng | Không lưu được vào database |

**Chọn cách này vì:** lịch sử chỉ cần sống trong lúc chương trình chạy. Nó vẫn là Command, chỉ bỏ phần khung class.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** cần hoàn tác, xếp hàng chờ, chạy lại, hoặc ghi lại ai đã làm gì.
- **Không nên dùng khi:** chỉ cần gọi một hàm. Bọc thành object thì chỉ dài thêm.
- **Bẫy:**
    - Nhớ thừa. Ở đây chỉ nhớ giá, không nhớ cả sản phẩm, nếu không thì undo giá lại kéo cả tồn kho về lúc cũ.
    - Đổi lịch sử trước khi ghi xong. Ghi lỗi thì lịch sử nói một đằng, dữ liệu một nẻo.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Tham số của `ShopController` | 13 | 1 |
| Dòng đổi trong `ShopController` khi thêm nhóm lệnh `price` | +40 -1 | 0 |
| Số file phải sửa hoặc thêm | 5 | 14 (3 file của test) |

Số file tăng nhiều vì hai hàm mới của `ProductRepository` phải có ở mọi lớp bọc. Đó là cái giá của
[Decorator](18-P5-decorator.md).

**Còn mở:**

- Sửa giá thẳng trong database rồi bấm undo thì giá đó bị ghi đè.
- Lịch sử không giới hạn độ dài, và mất khi tắt chương trình.

## 7. Tự kiểm tra

**Câu 1.** Hoàn tác thao tác "nhân đôi số lượng" bằng cách chia đôi có an toàn không?

<details>
<summary>Đáp án</summary>

Với số nguyên thì trong ca này đúng, nhưng chỉ cần có giới hạn tối đa hay làm tròn là sai. Nhớ giá trị cũ thì luôn đúng.

</details>

**Câu 2.** Đang giữ hai hàm thì có lưu lịch sử vào database để mai mở lại được không?

<details>
<summary>Đáp án</summary>

Không. Hàm không lưu được như dữ liệu. Phải đổi sang cách giữ giá trước và giá sau.

</details>

**Câu 3.** Undo hai lần, rồi làm một thao tác mới. Redo còn mấy bước?

<details>
<summary>Đáp án</summary>

Không còn bước nào. Thao tác mới xóa hết danh sách redo.

</details>
