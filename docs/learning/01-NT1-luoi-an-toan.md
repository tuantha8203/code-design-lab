# NT1. Lưới an toàn

> **Plan:** [01-NT1-luoi-an-toan](../plans/01-NT1-luoi-an-toan.md) · **Nhóm:** Nền tảng

**Nhớ một câu:** trước khi sửa cấu trúc code, chụp lại những gì chương trình đang làm, để lỡ làm khác đi thì biết ngay.

## 1. Vấn đề

Trong hàm `checkout` ở bản code đầu tiên có đoạn chặn không cho giảm quá tiền hàng:

```java
discount = coupon.getValue();
if (discount > subtotal) {
    discount = subtotal;
}
```

Thử xóa đoạn `if` này rồi chạy cả 31 test đang có: **xanh hết**. Trong khi đó, một đơn dùng mã giảm 300.000đ ra tổng
tiền `-60000`.

Lý do: luật này được chép ở hai nơi, `cart show` và `checkout`. Test chỉ kiểm tra bản ở `cart show`. Nhìn tên test thì
tưởng luật đã được kiểm tra, thật ra chỉ một nửa.

Sắp tới phải sửa cấu trúc của gần như mọi file. Với bộ test như vậy thì làm hỏng mà không hay biết.

## 2. Khái niệm chính

### Refactor (cải tổ code)

- **Là gì:** đổi cấu trúc code mà giữ nguyên những gì chương trình làm.
- **Ví dụ:** tách một hàm 100 dòng thành bốn hàm nhỏ, mọi lệnh vẫn in ra y như cũ.
- **Dễ nhầm với:** sửa bug hoặc thêm tính năng. Hai việc đó đổi hành vi. Làm chung một lượt với refactor thì khi test đỏ
  không biết do bên nào.

### Characterization test (test chụp hành vi)

- **Là gì:** test ghi lại chương trình **đang** làm gì, kể cả khi điều đó sai.
- **Ví dụ:** đơn chưa giao mà vẫn hoàn tất được. Đó là bug, nhưng test vẫn ghi lại đúng như vậy.
- **Dễ nhầm với:** test thông thường. Test thông thường nói chương trình **nên** làm gì.

### Golden master (bản chụp mẫu)

- **Là gì:** một dạng characterization test. Chạy một kịch bản dài, lưu toàn bộ kết quả vào file mẫu, những lần sau so
  với file đó.
- **Ví dụ:** giống chụp ảnh căn phòng trước khi dọn. Dọn xong so với ảnh là biết thiếu món nào.

### Phần không ổn định

- **Là gì:** những thứ mỗi lần chạy mỗi khác, dù code không đổi: ngày hôm nay, số ngẫu nhiên, thứ tự không quy định.
- **Vì sao phải loại bỏ:** để lại thì hôm sau test đỏ dù không ai sửa gì.
- **Ví dụ:** kịch bản viết `<TODAY>` thay cho ngày thật, và không dùng chế độ thanh toán ngẫu nhiên.

### Thử phá (mutation)

- **Là gì:** cố ý làm hỏng code một chỗ, rồi xem có test nào đỏ không.
- **Ví dụ:** chính là việc xóa đoạn `if` ở mục 1. Không test nào đỏ nghĩa là chỗ đó chưa được bảo vệ.

## 3. Áp dụng trong dự án

`GoldenMasterTest` chạy 96 lệnh trong `scenario.txt`, ghi lại cả lệnh lẫn kết quả, rồi so với `scenario.golden.txt`:

```
> cart show hoa-mai SALE10
subtotal=300000
discount=30000
shipping=30000
total=300000

> checkout hoa-mai SALE10
OK order 1 total=300000
```

Kịch bản luôn gọi `cart show` rồi `checkout` với cùng một mã, nên cả hai bản của luật đều được kiểm tra. Xóa lại đoạn
`if` ở mục 1 thì golden master đỏ ngay, báo đúng dòng `checkout` đã đổi kết quả.

Khi cố ý đổi hành vi thì chạy với `-Dgolden.update=true` để ghi lại file mẫu, rồi đọc `git diff` của file đó. Phần khác
nhau chính là những gì đã đổi.

## 4. Các cách đã cân nhắc

| Cách | Được gì | Mất gì |
| --- | --- | --- |
| Dùng luôn 31 test cũ | Không tốn công | Bỏ lọt 3 trên 4 lần thử phá |
| Viết thêm test cho từng luật | Đỏ là biết luật nào hỏng | Phải hiểu hết code trước, mà lúc này chưa hiểu hết |
| **Golden master** | Bao được nhiều hành vi trong một lần, không cần hiểu hết code | Chỉ báo khác ở dòng nào, không báo luật nào hỏng |

**Chọn cách này vì:** code cũ chưa đọc kỹ và sắp bị sửa khắp nơi, nên cần bao phủ rộng trước. 31 test cũ vẫn giữ lại để
chạy cùng.

## 5. Khi nào dùng, khi nào không

- **Nên dùng khi:** sắp sửa cấu trúc của code cũ mà chưa có test đáng tin.
- **Không nên dùng khi:** kết quả có nhiều phần không ổn định mà không loại ra được, hoặc định dạng đầu ra đổi liên tục.
- **Bẫy:**
    - Tưởng xanh là đúng. Xanh chỉ nghĩa là "giống lần trước", kể cả bug cũ.
    - Cập nhật file mẫu mà không đọc phần khác nhau. Lúc đó lưới mất tác dụng.
    - File biên dịch còn sót từ nhánh khác làm test chạy trên code không phải của mình. Dùng `mvn clean test`.

## 6. Kết quả

| Chỉ số | Trước | Sau |
| --- | --- | --- |
| Số lần thử phá bắt được | 1 trên 4 | 4 trên 4 |
| Mã lỗi có trong golden master | 0 trên 11 | 11 trên 11 |
| Số test | 31 | 32 |

**Còn mở:** `cart add` chỉ so với tồn kho, không tính hàng đang nằm trong giỏ của người khác. Có phải chủ ý không thì
cần hỏi người làm nghiệp vụ.

## 7. Tự kiểm tra

**Câu 1.** Golden master đang ghi lại một bug. Có nên sửa bug đó ngay trong lúc refactor không?

<details>
<summary>Đáp án</summary>

Không. Ghi lại rồi sửa thành một bước riêng. Nếu sửa chung, file mẫu đổi và không phân biệt được chỗ nào do sửa bug, chỗ
nào do refactor làm hỏng.

</details>

**Câu 2.** Một test in ra giờ hiện tại rồi so với file mẫu. Chuyện gì xảy ra?

<details>
<summary>Đáp án</summary>

Lần nào chạy cũng đỏ. Phải thay giờ bằng một ký hiệu cố định trước khi so, hoặc đưa vào một đồng hồ đứng yên.

</details>

**Câu 3.** Có 200 test xanh, vậy đã đủ an toàn để refactor chưa?

<details>
<summary>Đáp án</summary>

Chưa biết được. Phải thử phá vài chỗ quan trọng. Nếu phá mà test vẫn xanh thì số lượng test không nói lên điều gì.

</details>
