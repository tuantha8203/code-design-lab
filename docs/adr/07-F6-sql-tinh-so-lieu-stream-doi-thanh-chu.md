# ADR 07. SQL tính số liệu báo cáo, stream đổi thành chữ

> **Plan:** [F6. Biến đổi dữ liệu bằng map/filter/reduce](../plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận

## Bối cảnh

Ba báo cáo (doanh thu, top sản phẩm, tiền giảm theo mã) được tính bằng SQL. Số liệu trả về là `long[]` và `List<String[]>`, rồi được nối
thành chữ bằng vòng lặp `StringBuilder`. Plan F6 đề nghị tính báo cáo bằng stream trên danh sách đơn.

## Các phương án

So sánh trong `LoopOrStreamTest`.

| | Vòng lặp | Stream | SQL (đang dùng) |
|---|---|---|---|
| Top sản phẩm, số dòng | 20 | 11 | 1 câu lệnh |
| Áp lần lượt nhiều mã giảm %, số dòng | 10 | 13, phải chế thêm một `record` | Không thử |
| Dữ liệu phải đọc để lấy 5 sản phẩm | Mọi đơn | Mọi đơn | 5 dòng |
| Quên cắt theo độ dài danh sách | Lỗi lúc chạy | Không mắc được | Không mắc được |
| Quên bỏ đơn đã hủy | Ra số sai | Ra số sai | Ra số sai |

## Quyết định

Không chọn một cách cho cả repo. Câu hỏi quyết định là **dữ liệu đang ở đâu, và các bước có phụ thuộc nhau không**:

- Dữ liệu ở database, cần vài con số: **SQL**. Ba báo cáo giữ nguyên câu truy vấn.
- Dữ liệu đã ở bộ nhớ, cần lọc, đổi, gom: **stream**. Phần in báo cáo dùng `map` và `joining`.
- Bước sau cần kết quả bước trước, hoặc mỗi vòng có ghi database: **vòng lặp**. `PriceCalculator`, `checkout`, `cancelOrder` giữ nguyên.

Số liệu trả về là `record` có tên: `Revenue`, `ProductSales`, `CouponReport`.

## Cái giá

- Luật "không tính đơn đã hủy" của báo cáo nằm trong SQL, nên chỉ test có database mới kiểm tra được.
- Đọc code báo cáo phải biết cả SQL lẫn Java.

## Khi nào xem lại

- Báo cáo cần tính trên dữ liệu không nằm trong database, ví dụ đơn nhập từ file: dùng stream.
- Khi chuyển một báo cáo từ SQL sang Java, để ý thứ tự: database này (`en_US.utf8`) xếp `SKUA` trước `SKU-B`, `String.compareTo` thì
  ngược lại.
