# ADR 03. Lỗi nghiệp vụ dùng exception có kiểu riêng

> **Plan:** [F4. Exception hay Result](../plans/08-F4-exception-hay-result.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận

## Bối cảnh

Lỗi nghiệp vụ và lỗi database đều là `RuntimeException`, controller bắt chung rồi in `getMessage()`. Khách thấy cả lỗi của
PostgreSQL. Mã lỗi là chuỗi gõ tay. Ba method `find...` trả `null` khi không tìm thấy.

## Các phương án

So sánh trong `ErrorStylesTest`, cùng một luồng checkout rút gọn.

| | `ShopException` | `Result` |
|---|---|---|
| Cần kết quả mà quên xử lý lỗi | Biên dịch được, lúc chạy mới nổ | Không biên dịch được |
| Không cần kết quả, bỏ qua giá trị trả về | Vẫn nổ | Im lặng, tưởng thành công |
| Lớp ở giữa | Không phải viết gì | Phải mở ra và chuyển tiếp |
| Chữ ký hàm cho biết có thể lỗi | Không | Có |

## Quyết định

| Loại lỗi | Ví dụ | Dùng gì |
|---|---|---|
| Nghiệp vụ | Mã hết hạn, hết hàng | `ShopException` mang một `ErrorCode` |
| Hạ tầng | Database lỗi | `RepositoryException`; khách thấy `INTERNAL_ERROR`, chi tiết ghi log |
| Lập trình | `Money` âm giữa phép tính | `IllegalArgumentException`; ở rìa xử lý như lỗi hạ tầng |
| Không tìm thấy | `findBySku` | `Optional`; service đổi thành `ShopException` |

Lý do chọn exception: mọi lỗi nghiệp vụ được xử lý y như nhau, ở một chỗ duy nhất là `ShopController.handle`. Bắt các lớp ở
giữa chuyển tiếp lỗi không mang lại gì. Vì xử lý như nhau nên chỉ cần một class và một `enum`, không cần mỗi lỗi một class.

## Cái giá

- Nhìn `checkout(...)` không biết nó có thể lỗi gì. Compiler không nhắc ai phải bắt.
- `ShopController.handle` vẫn có một `catch (RuntimeException)` cuối cùng: ghi log rồi trả `INTERNAL_ERROR`. Bản đầu chỉ bắt
  `RepositoryException`, và giỏ hàng có tổng tiền tràn kiểu `long` làm dừng CLI. Bắt rộng ở đây chấp nhận được vì nó nằm ở
  rìa và không nuốt lỗi.
- Lệnh thiếu hoặc sai tham số (`order show abc`) cũng ra `INTERNAL_ERROR`, dù thật ra là lỗi người dùng gõ.

## Khi nào xem lại

- Người gọi cần phản ứng khác nhau theo từng lỗi, hoặc lỗi phải mang thêm dữ liệu (còn thiếu bao nhiêu để đủ đơn tối thiểu).
