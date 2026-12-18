# Learning — F6. Biến đổi dữ liệu bằng map/filter/reduce

> **Plan:** [../plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md](../plans/25-F6-bien-doi-du-lieu-bang-map-filter-reduce.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Xử lý tập dữ liệu như chuỗi phép biến đổi trên dữ liệu bất biến, thay cho vòng lặp với biến cộng dồn.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Vấn đề:** vòng lặp với biến cộng dồn bắt người đọc chạy code trong đầu mới biết nó tính gì. Biến bị sửa liên tục nên dễ quên bỏ một
  trường hợp, quên đặt lại biến, hoặc cắt lệch một phần tử.
- **Nó là gì:** mô tả kết quả bằng một chuỗi phép biến đổi: giữ lại cái nào (`filter`), đổi thành gì (`map`), gom và cộng ra sao
  (`groupingBy`, `reduce`). Không có biến nào bị sửa giữa chừng.
- **Nó làm loại thay đổi nào rẻ đi:** thêm một điều kiện lọc, đổi cách gom, đổi cách sắp xếp: thường là thêm hoặc sửa một dòng.
- **SQL cũng là cách viết này:** `WHERE` là `filter`, `GROUP BY` là `groupingBy`, `SUM` là `reduce`. Các báo cáo trong repo đã theo cách
  mô tả từ đầu.
- **Bẫy khi dùng quá đà:** kéo cả database vào bộ nhớ để được viết stream; nhét việc có tác dụng phụ (ghi database, gọi mạng) vào `map`;
  ép một vòng lặp có bước sau phụ thuộc bước trước thành `reduce` khó đọc.

**Nếu danh sách đơn đã có sẵn trong bộ nhớ thì chọn gì?** Stream. Dữ liệu không nằm trong database thì SQL không có gì để hỏi, mà "lọc, trải
ra, gom, cộng, sắp xếp, cắt" đúng là những việc stream có sẵn tên gọi. Câu hỏi quyết định là **dữ liệu đang ở đâu**: ở database thì SQL, ở
bộ nhớ thì stream, còn khi từng bước phụ thuộc nhau thì vòng lặp.

## Trước và sau

Plan này không có CR riêng, nên so trên chính phần báo cáo.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số chỗ dùng `long[]` hoặc `String[]` cho số liệu báo cáo | 3 | 0 |
| Vòng lặp nối chuỗi trong `ReportService` | 2 | 0 |
| Dòng đổi trong code cũ | | +32 -39 |
| File golden | | Không đổi |

## Lựa chọn OOP hay FP

- **Phương án đã chọn:** tùy chỗ. SQL tính số liệu, stream đổi thành chữ, vòng lặp cho tính giá và đặt hàng.
- **Câu hỏi quyết định lựa chọn:** dữ liệu đang ở đâu, và bước sau có cần kết quả bước trước không?
- **ADR:** [07-F6-sql-tinh-so-lieu-stream-doi-thanh-chu.md](../adr/07-F6-sql-tinh-so-lieu-stream-doi-thanh-chu.md)

## Điều học được (sau khi refactor)

- **Stream ngắn hơn khi các phần tử độc lập nhau** (top sản phẩm: 11 dòng so với 20), **dài hơn khi chúng phụ thuộc nhau** (áp lần lượt
  nhiều mã: 13 dòng so với 10).
- **Stream bớt được lỗi kỹ thuật, không bớt được lỗi nghiệp vụ.** `limit` không thể cắt quá danh sách, nhưng quên `filter` đơn đã hủy thì
  vẫn ra số sai.
- **Đặt tên cho số liệu có lợi hơn là đổi vòng lặp.** `usage.discount()` đọc là hiểu, `rows.get(i)[2]` thì phải đi tìm comment.
- **Plan có thể nhắm vào một nỗi đau không tồn tại.** Repo không có vòng lặp `HashMap` nào để thay. Đọc code trước đã tránh được việc kéo
  cả database vào bộ nhớ.

## Câu hỏi còn mở

- `CouponUsage` (interface đếm lượt dùng) và `CouponReport` (số liệu) có tên gần nhau, người mới đọc dễ nhầm.
- `ExportService` chỉ cần `findAll` mà phải nhận cả `ReportQueries`.
