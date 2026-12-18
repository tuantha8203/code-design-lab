# P6. Facade

> **Nhóm:** Design pattern · **Thứ tự làm:** 23/27 · **Spec:** [../spec.md](../spec.md) · **Learning:** [../learning/23-P6-facade.md](../learning/23-P6-facade.md)  
> Trước: [P11. Observer](22-P11-observer.md) · Sau: [P12. Template Method](24-P12-template-method.md)

**Về nhóm Design pattern:** Mỗi pattern một plan, áp vào một chỗ riêng trong code-design-lab. Plan nào cũng có dòng "Không nên dùng khi": biết lúc không dùng quan trọng ngang biết cách dùng. Tài liệu chung cho cả nhóm là mục 6 và bảng "Catalog design pattern" trong phần Tra cứu.

Làm theo 5 bước trong [Cách đi một plan](../spec.md#cách-đi-một-plan).

## Nội dung

- **Ý tưởng:** một cửa vào đơn giản che một nhóm thành phần phức tạp.
- **Chỗ áp dụng:** `OrderService.checkout(customer, couponCodes)`. Nó đã là Facade: che giỏ hàng, luật kiểm tra, tính giá, thanh toán,
  lưu đơn, trừ kho và sự kiện. Không tạo thêm `CheckoutService`, vì class đó chỉ chuyển tiếp mà không che thêm gì.
- **Nỗi đau:** CR12. Luồng checkout không bị chép, cả ở bản thô: CLI và REST cùng gọi `orderService.checkout`. Thứ bị chép là phần
  "keo" quanh nó: đọc tham số, gom mã giảm giá, đổi lỗi, nhớ vị trí trong `long[]`. Các plan trước đã dọn gần hết; còn lại việc đổi
  số lượng và mã giảm giá từ dữ liệu thô, đang nằm trong `ShopController`.
- **Việc làm:**
  1. Dọn đường, không đổi hành vi: đưa việc đổi số lượng và mã giảm giá thành một class nhỏ trong `controller`, hai giao diện dùng chung.
  2. CR12: viết 21 test API trước (đỏ), rồi `ApiController`, `Json`, `Main.startApi` và `Main.stopApi`.
- **Quyết định:**
  - `ApiController` chỉ nhận ba service nó cần: `ProductService`, `CartService`, `OrderService`. Không gom mọi thứ vào một `ShopFacade`.
  - Lỗi sang HTTP status bằng `switch` trên `ErrorCode`, không có `default`: thêm mã lỗi mà quên chọn status thì không biên dịch được.
    Bảng này là chuyện của HTTP nên nằm trong `ApiController`, không nằm trong enum. `BAD_REQUEST`, `NOT_FOUND`, `METHOD_NOT_ALLOWED`
    chỉ có ở API nên không thêm vào `ErrorCode`.
  - Mã giảm giá rỗng (`{"coupons":[""]}`) trả `400 BAD_REQUEST`. Yêu cầu CR12 không nói tới.
  - CLI và REST chạy ở hai luồng mà trạng thái dùng chung không an toàn, nên có một khóa chung. Đọc body xong mới lấy khóa; bản thô
    đọc body khi đang giữ khóa nên một client chậm làm đứng cả CLI.
  - API chỉ nghe trên `127.0.0.1`.
  - Chỉ làm 5 endpoint trong yêu cầu CR12. `docs/spec.md` ghi "làm được mọi việc CLI làm được", rộng hơn phạm vi này.
- **Không nên dùng khi:** Facade bắt đầu chứa logic nghiệp vụ. Khi đó nó thành God class mới; giữ nó mỏng, chỉ điều phối. Cũng không
  cần khi phía sau chỉ có một thành phần.
- **Xong khi:** luồng checkout chỉ được viết ở một chỗ; CLI và REST chỉ chuyển đổi đầu vào và đầu ra; `OrderService` không đổi khi làm CR12.

## Đánh dấu hoàn thành

- [x] Đạt dòng "Xong khi" ở trên
- [x] Làm lại CR12 trên code mới và điền cột "sau refactor" trong nhật ký đau
- [x] Hoàn thành file learning [`docs/learning/23-P6-facade.md`](../learning/23-P6-facade.md)
