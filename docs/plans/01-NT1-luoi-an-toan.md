# NT1. Lưới an toàn

> **Nhóm:** Nền tảng · **Thứ tự làm:** 1/27 · **Spec:** [../spec.md](../spec.md) ·
> **Learning:** [../learning/01-NT1-luoi-an-toan.md](../learning/01-NT1-luoi-an-toan.md)  
> Sau: [F1. Bất biến và value object](02-F1-bat-bien-va-value-object.md)

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan). NT1 không có CR đi kèm, nên bỏ qua bước 4.

## Nội dung

- **Kiến thức:** refactor là đổi cấu trúc mà giữ nguyên hành vi; characterization test; golden master; loại bỏ phần
  không ổn định trước khi so sánh; thử phá code để biết lưới an toàn bắt được gì và bỏ lọt gì.
- **Chỗ áp dụng:** toàn bộ code-design-lab trên nhánh `refactor` (tách từ `main`, tức `v1-naive`).
    - Báo cáo đã có 5 test e2e nhưng chỉ với 2 đơn. Phần tính tiền chỉ được kiểm tra qua từng kịch bản riêng lẻ.
    - 13 CR ở giai đoạn 1 cho thấy chỗ dễ vỡ nhất là phần tính tiền và luật mã:
        - CR1: `cart show` lệch `checkout`;
        - CR3: 6 tính năng cũ hỏng giữa chừng;
        - CR7: `complete` một đơn chưa giao vẫn được.
    - Báo cáo không nhìn thấy `cart show`. Vì vậy golden master phải ghi lại **mọi lệnh**, không chỉ 4 báo cáo.
- **Chỉ thêm test, không sửa `src/main`.** NT1 là lưới an toàn cho các plan sau. Nếu phải sửa code chính để test được
  thì dừng lại, ghi vào learning, rồi hỏi trước khi làm.

## Việc làm

### 1. Chuẩn bị

- [x] Tạo nhánh `refactor` từ `main`.
- Chạy 31 test e2e, ghi thời gian chạy vào learning.

### 2. Golden master dạng "kịch bản lệnh"

Golden master ở đây là một kịch bản lệnh: một file chứa các lệnh, một test chạy lần lượt từng lệnh qua `Main.handle`,
ghi lại cả lệnh lẫn kết quả thành một bản ghi, rồi so bản ghi đó với file mẫu.

| File                                                        | Nội dung                                                                |
|-------------------------------------------------------------|-------------------------------------------------------------------------|
| `src/test/resources/golden/scenario.txt`                    | Kịch bản: mỗi dòng một lệnh. Bỏ qua dòng trống và dòng bắt đầu bằng `#` |
| `src/test/resources/golden/scenario.golden.txt`             | File mẫu: bản ghi đã kiểm tra bằng tay                                  |
| `src/test/java/io/github/tuantha8203/GoldenMasterTest.java` | Test chạy kịch bản và so với file mẫu                                   |

Định dạng bản ghi: mỗi lệnh là dòng `> <lệnh>`, tiếp theo là kết quả, rồi một dòng trống.

```
> cart show hoa-mai SALE10
subtotal=300000
discount=30000
shipping=30000
total=300000

> checkout hoa-mai SALE10
OK order 1 total=300000
```

`GoldenMasterTest` tự dựng database riêng: tạo lại schema `test`, không dùng chung `setUp` của `MainE2ETest`.

### 3. Loại bỏ phần không ổn định

| Phần không ổn định                             | Cách xử lý                                                                                                                       |
|------------------------------------------------|----------------------------------------------------------------------------------------------------------------------------------|
| `created_on` lấy từ `LocalDate.now()`          | Kết quả: thay ngày hôm nay bằng `<TODAY>` trước khi so                                                                           |
| Hạn mã so với `LocalDate.now()`                | Kịch bản: viết `<TODAY>` và `<YESTERDAY>`. Test thay bằng ngày thật trước khi chạy, và thay ngược lại trong kết quả              |
| Ngày hôm nay đổi giữa chừng (chạy qua nửa đêm) | Lấy ngày hôm nay **một lần** ở đầu test, dùng cho cả hai chiều thay thế                                                          |
| `payment set random`                           | Không dùng trong kịch bản                                                                                                        |
| Thứ tự dòng trong báo cáo                      | Kiểm tra mọi truy vấn báo cáo có `ORDER BY` đủ để phá thế hoà (ví dụ `qty DESC, sku`). Thiếu thì ghi vào learning, **không sửa** |
| Id đơn hàng                                    | Ổn định, vì schema mới thì id bắt đầu từ 1                                                                                       |
| Xuống dòng, bảng mã                            | Đọc và ghi file bằng UTF-8, đổi `\r\n` thành `\n` trước khi so                                                                   |

### 4. Kịch bản phải có

- **Sản phẩm:**
    - ít nhất 5 SKU;
    - có giá lẻ (ví dụ `99999`) để thấy chỗ làm tròn;
    - có SKU tồn kho thấp, đủ để gặp `OUT_OF_STOCK`.
- **Mã giảm giá:**
    - PERCENT không trần;
    - PERCENT có trần, chạm trần;
    - PERCENT có trần, không chạm trần;
    - FIXED nhỏ hơn tạm tính;
    - FIXED lớn hơn tạm tính;
    - mã hết hạn hôm qua (`<YESTERDAY>`);
    - mã hết hạn đúng hôm nay (`<TODAY>`, vẫn dùng được);
    - đơn tối thiểu **đúng bằng** tạm tính;
    - mã 1 lượt dùng cho 2 khách.
- **Khách:** ít nhất 4 khách. Mỗi khách `cart show` rồi `checkout` với **cùng** mã, để bắt lỗi lệch kiểu CR1.
- **Lỗi:**
    - mỗi mã lỗi của bản `v1-naive` xuất hiện ít nhất một lần;
    - `payment set fail`, rồi checkout: không có đơn nào được tạo;
    - `payment set ok`, rồi checkout lại.
- **Trạng thái đơn:**
    - `order show` ở mỗi trạng thái;
    - `ship`, rồi `complete`;
    - `complete` một đơn chưa `ship`.
- **Báo cáo:**
    - `report revenue <TODAY>`;
    - `report revenue` một ngày cố định không có đơn;
    - `report top-products` có 2 SKU bằng số lượng;
    - `report top-products` với `n` lớn hơn số SKU đã bán;
    - `report discounts`;
    - `report export csv`.

Gặp hành vi trông như bug (ví dụ `complete` đơn chưa `ship` vẫn `OK`): **ghi đúng như hiện tại**, thêm dòng `#` giải
thích trong `scenario.txt`, ghi vào mục "Hành vi lạ" của learning. Không sửa trong NT1.

### 5. Ghi, kiểm tra và cập nhật file mẫu

- **Chưa có `scenario.golden.txt`:** test ghi bản ghi ra file đó rồi **đỏ** với thông báo "đã tạo file mẫu, kiểm tra
  bằng tay rồi chạy lại".
- Đọc file mẫu. Tính tay ít nhất 5 con số:
    - một PERCENT chạm trần;
    - một FIXED lớn hơn tạm tính;
    - một `total`;
    - doanh thu ngày hôm nay;
    - tổng giảm của một mã.

  Sai thì sửa kịch bản, không sửa file mẫu bằng tay.
- **Từ lần sau:** so từng byte. Khác thì ghi bản ghi thật ra `target/golden/scenario.actual.txt`, rồi đỏ với thông
  báo có số dòng đầu tiên khác, dòng mong đợi và dòng thật. Không để JUnit in nguyên hai chuỗi dài.
- **Khi đổi hành vi có chủ đích** (ở các plan sau, khi làm lại CR): chạy với `-Dgolden.update=true` để ghi đè file
  mẫu. Sau đó đọc `git diff` của file mẫu: diff đó chính là bản mô tả thay đổi hành vi.

### 6. Thử phá

Mỗi lần thử phá theo cùng các bước:

1. Sửa tạm một chỗ trong `src/main`.
2. Chạy `mvn test`.
3. Ghi lại test nào đỏ: golden master, test e2e cũ, cả hai, hoặc không test nào.
4. Hoàn tác bằng `git checkout -- src/main`.

| # | Sửa tạm                                               | Kỳ vọng                                       |
|---|-------------------------------------------------------|-----------------------------------------------|
| 1 | PERCENT: làm tròn xuống thành `Math.round`            | Golden đỏ nhờ giá lẻ                          |
| 2 | Đơn tối thiểu: `<` thành `<=`                         | Golden đỏ nhờ ca "đúng bằng"                  |
| 3 | FIXED: bỏ phần kẹp về tạm tính                        | Golden đỏ nhờ ca "FIXED lớn hơn"              |
| 4 | Phí ship chỉ trong `cart show`: `30000` thành `25000` | Golden đỏ nhờ ca `cart show` trước `checkout` |

Lần nào golden master không đỏ thì bổ sung kịch bản cho tới khi đỏ, rồi ghi lại vào learning.

## Xong khi

- `git diff main -- src/main` trống.
- 31 test e2e và golden master đều xanh khi chạy bằng `mvn clean test` (không để sót file build của nhánh khác). Chạy
  **2 lần liên tiếp** vẫn xanh.
- Mọi mã lỗi của `v1-naive` có trong `scenario.golden.txt`.
- Cả 4 lần thử phá đều làm golden master đỏ.
- Toàn bộ test chạy dưới 30 giây.
- Gắn tag `v2-safety-net` và push.

## Tài liệu

- Mục 7.1: bốn tiêu chí của test tốt; false positive.
- Mục 9.1: refactor và "hai chiếc mũ".
- Mục 9.3: characterization test và golden master.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Hoàn thành file learning [`docs/learning/01-NT1-luoi-an-toan.md`](../learning/01-NT1-luoi-an-toan.md)