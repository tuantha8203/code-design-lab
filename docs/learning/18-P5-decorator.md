# Learning — P5. Decorator

> **Plan:** [../plans/18-P5-decorator.md](../plans/18-P5-decorator.md) · **Spec:** [../spec.md](../spec.md)

Viết phần "Tóm tắt" trước khi refactor, các phần còn lại sau khi refactor xong.

## Mục tiêu học

Bọc thêm hành vi quanh một object có cùng interface, không sửa object gốc.

## Tóm tắt bằng lời của mình (trước khi refactor)

- **Nó là gì:** một class bọc quanh một object cùng interface, để thêm hành vi mà không sửa object đó.
    - Người gọi không biết có lớp bọc. Object bên trong cũng không biết.
    - Bọc được nhiều lớp, ghép trong `Main`.
    - Adapter đổi interface và giữ hành vi. Decorator giữ interface và thêm hành vi.
- **Nó làm loại thay đổi nào rẻ đi:** thêm, bỏ hoặc đổi những việc kỹ thuật quanh một lời gọi: log, thử lại, cache, đo thời gian.
    - Viết một lần, bọc được mọi class cùng interface.
    - Code nghiệp vụ và class gọi ra ngoài không phải sửa.
- **Bẫy khi dùng quá đà:**
    - Thứ tự bọc làm đổi kết quả, mà compiler không nhắc.
    - Thử lại một việc không an toàn khi làm hai lần, ví dụ trừ tiền.
    - Cache quên xóa khi dữ liệu thay đổi.
    - Bọc quá nhiều lớp thì khó lần ra hành vi nào đến từ đâu.

## Trước và sau

"Trước" là bản thô ở nhánh `naive-cr`. Bản đó làm cả SMS và hoàn tiền, còn lần này thì chưa, nên số liệu chỉ để tham khảo.

| Chỉ số | Trước refactor | Sau refactor |
| --- | --- | --- |
| Số file phải sửa hoặc thêm khi làm CR8 | 9 | 13 (3 file test) |
| File code cũ phải sửa | 7 | 3 |
| Dòng đổi trong code cũ | +220 -52 | +47 -6 |
| Vòng lặp thử lại | 2 | 1 |
| Bug sinh ra khi làm CR8 | 0 | 0 |
| Thời gian làm CR8 (giờ) | không đo | không đo |

## Điều học được (sau khi refactor)

- **Lớp bọc cùng interface thì không ai biết nó có ở đó.** `checkout`, hai cổng và `JdbcProductRepository` không phải sửa khi thêm log,
  thử lại và cache.
- **Thứ tự bọc là một quyết định.** Log trong, thử lại ngoài thì có 3 dòng log; đổi lại thì chỉ còn 1. Compiler không nhắc, nên
  có test cho cả hai, và `Main` có comment giải thích.
- **Kiểu trả về quyết định bọc được gì.** Với `boolean`, lớp thử lại không phân biệt được "bị từ chối" với "lỗi tạm thời".
- **Hợp đồng giúp các lớp hiểu nhau.** Lớp log không biết có ai đang thử lại, nhưng đếm được số lần thử nhờ cùng `paymentRef` là
  cùng một lần thanh toán.
- **Decorator phải qua contract test như mọi implementation khác (S3).**
- **Cache đúng khi mọi lần ghi đi qua nó.** Hàm `updateMaxPerOrder` của CR11 không có trong bản thô, nên rất dễ quên.

## Câu hỏi còn mở

- `CountingProductRepository` có 3 trên 4 hàm chỉ chuyển tiếp. Interface càng rộng thì Decorator càng nhiều code kiểu này.
- Cache giữ chung object `Product`, mà class này có setter. Chưa ai gọi setter, nhưng có nên đổi `Product` thành record không?
- SDK QuickPay bản thử không chặn trùng mã, nên chưa chứng minh được là khách không bị trừ tiền hai lần.
- Khi có SMS (CR6) thì cần thử lại cho `Notifier`. Viết thêm một lớp, hay truyền hành vi vào như một hàm? (F5)
