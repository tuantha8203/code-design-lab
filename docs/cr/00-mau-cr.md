# Mẫu file CR

Mọi file trong `docs/cr/` viết theo mẫu và quy ước dưới đây. Giai đoạn 2 điền cột "Sau refactor" trong chính các file
này.

## Mẫu

````markdown
# CR<số>: <Tên CR>

- **Nhánh:** `naive-cr`
- **Nhật ký tổng:** [nhat-ky-dau.md](../nhat-ky-dau.md)
- **Plan liên quan:** <Mã (Tên)>, <Mã (Tên)>

## Yêu cầu

<1–3 câu bối cảnh: ai cần, vì sao cần.>

### 1. <Nhóm yêu cầu thứ nhất>

<Bảng lệnh / luật / output. Mỗi lệnh mới ghi đúng chuỗi trả về.>

### 2. <Nhóm yêu cầu thứ hai>

<...>

### Ví dụ

| <Cột tình huống> | <Cột kết quả> |
|---|---|
| ... | ... |

### Test

| Test | Kiểm tra |
|---|---|
| `tenTest` | <Một dòng: làm gì → mong đợi gì> |

## Phân tích

### <Câu hỏi hoặc vấn đề thứ nhất>

<Hiện trạng code, các cách làm (bảng "Cách | Vấn đề" nếu có nhiều cách), cách được chọn và lý do.>

### Những điểm dễ bỏ sót

<!-- Tuỳ chọn. Không ghi ai nghĩ ra. -->

- ...

## Giải pháp đề xuất

### <Thành phần, ví dụ: `OrderService`>

- ...

## Chỗ phải sửa

| File | Việc |
|---|---|
| `<đường dẫn>` (mới) | ... |
| `<đường dẫn>` | ... |

## Cái giá còn lại

- **<Vấn đề, một câu in đậm>.** <Giải thích ngắn.>

## Hướng lâu dài

- **<Mã (Tên)>:** <Giải quyết cái giá nào ở trên, bằng cách nào.>

## Kết quả trên bản thô

### Trước khi sửa code (chỉ có test)

```
<dòng Tests run ... hoặc lỗi biên dịch>
```

<Vì sao đỏ.>

| Test | Vì sao đã xanh |
|---|---|
| `tenTest` | <Chỉ khi có test xanh ngay từ đầu> |

### Sau khi sửa code

```
<dòng Tests run ...>
```

### Thống kê commit

Commit `<hash ngắn>` (`<message>`). Lệnh: `git --no-pager show --stat=200 --numstat HEAD`

```
<output nguyên văn>
```

### Số liệu

| Chỉ số | Giá trị |
|---|---|
| Số file | <tổng>: <x file code cũ sửa> + <y file mới> + <z test> |
| Số dòng | +<a> -<b> |
| Code cũ phải sửa | <File +a -b, ...> (tổng +a -b) |
| File mới | <File +a, ...> |
| Test | +<a> -<b> (<n> test mới; test cũ phải sửa nếu có) |
| Số chỗ phải sửa | <tổng>: <File n (liệt kê)>, ..., <k> file mới (<tên>) |
| <Chỉ số riêng của CR, nếu có> | ... |
| Bug | <số và mô tả ngắn> |
| Rủi ro | <ngắn> |

### Ghi chú

- **<Nhận xét, một câu in đậm>.** <Giải thích> (<Tên smell>).

## Sau refactor

| Chỉ số | Bản thô | Sau refactor |
|---|---|---|
| Số file | | |
| Số dòng | | |
| Số chỗ phải sửa | | |
| <Chỉ số riêng 1> | | |
| Bug / rủi ro | | |
````

## Quy ước

| Mục               | Quy ước                                                                                                                                                                                                                                                                                         |
|-------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| Tên file          | `<2 chữ số>-CR<số>-<ten-khong-dau>.md`                                                                                                                                                                                                                                                          |
| Thứ tự mục        | Luôn theo đúng thứ tự trong mẫu. Mục không có nội dung thì bỏ hẳn, trừ mục tuỳ chọn "Những điểm dễ bỏ sót". Lần chạy test giữa chừng đáng chú ý thì ghi vào **Ghi chú**, kèm dòng `Tests run` trong câu văn.                                                                                    |
| Plan liên quan    | Ghi mã kèm tên nếu có mã: `S2 (Open/Closed)`, `P3 (Adapter)`. Chưa có mã thì ghi tên.                                                                                                                                                                                                           |
| Người đề xuất     | Không ghi ai nghĩ ra giải pháp. Chỉ có "Giải pháp đề xuất".                                                                                                                                                                                                                                     |
| Bảng Test         | Mỗi test một dòng. Test xanh ngay từ đầu ghi trong bảng "Vì sao đã xanh".                                                                                                                                                                                                                       |
| Tên trong code    | Tên class, hàm, lệnh, mã lỗi, cột, bảng đều để trong backtick.                                                                                                                                                                                                                                  |
| Tiền              | Trong câu văn: `150.000đ`. Trong lệnh, output, code: số trơn `150000`.                                                                                                                                                                                                                          |
| Smell, pattern    | Giữ tên tiếng Anh. Smell ghi trong ngoặc ở cuối gạch đầu dòng của **Ghi chú**.                                                                                                                                                                                                                  |
| Số chỗ phải sửa   | Trong file đã có trước CR: mỗi field, hàm, nhánh `if`, khối code, hoặc khối import (nhiều dòng import trong cùng một file tính chung) bị thêm hoặc sửa là **1 chỗ**. Mỗi **file mới** (class, migration) là **1 chỗ**. **Không tính:** file test, và code của bên thứ ba chép nguyên vào (SDK). |
| Thống kê commit   | Ghi commit và lệnh đã chạy. Dùng `--stat=200 --numstat` để thanh `+++---` không bị thu nhỏ và có số chính xác từng file.                                                                                                                                                                        |
| Bảng Sau refactor | 4 dòng cố định (Số file, Số dòng, Số chỗ phải sửa, Bug / rủi ro), cộng 1–3 dòng riêng của CR. Cột "Bản thô" điền sẵn, cột "Sau refactor" để trống.                                                                                                                                              |