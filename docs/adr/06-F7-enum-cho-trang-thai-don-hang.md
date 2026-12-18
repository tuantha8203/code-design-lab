# ADR 06. Dùng enum cho trạng thái đơn hàng

> **Plan:** [F7. Mô hình hóa trạng thái bằng kiểu](../plans/21-F7-mo-hinh-hoa-trang-thai-bang-kieu.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận, thay cho State pattern của P10

## Bối cảnh

P10 đưa trạng thái đơn hàng vào State pattern: 4 trạng thái, 3 bước chuyển, 6 file. Bước chuyển sai bị chặn lúc chạy. Các trạng thái
không có dữ liệu riêng và không có cách xử lý riêng, chỉ khác nhau ở bước được đi.

## Các phương án

So sánh trong `OrderLifecycleStylesTest`, với yêu cầu thêm trạng thái "Đang hoàn tiền". Các dòng về compiler đã được thử biên dịch
thật.

| | A. State pattern | B. `enum` và bảng chuyển | C. Mỗi trạng thái một kiểu |
|---|---|---|---|
| Chỗ phải thêm hoặc sửa | 4 | 3 | 6 |
| Giao một đơn đã hủy | Lỗi lúc chạy | Lỗi lúc chạy | Không biên dịch được |
| Quên luật của trạng thái mới | Biên dịch được, đơn bị kẹt | Không biên dịch được | Không biên dịch được, trừ chỗ đọc từ database |
| Đổi qua lại với chuỗi trong database | Tự viết | Có sẵn | Tự viết cả hai chiều |

## Quyết định

Dùng **B**: `enum OrderStatus` với `moveTo(target)`. Bảng chuyển là một `switch` không có `default`.

Lý do:

- Trạng thái chỉ khác nhau ở bước được đi, và đó là việc của một cái bảng.
- Phương án C chặt nhất, nhưng mọi lệnh đều bắt đầu bằng việc đọc đơn từ database, nên lệnh nào cũng vẫn phải kiểm tra lúc chạy.
  Phần được compiler bảo vệ sau đó chỉ còn một, hai dòng.

## Cái giá

- `order.status().moveTo(SHIPPING)` với đơn đã hủy vẫn biên dịch được. Test thử đủ 16 cặp trạng thái thay cho compiler.
- Người gọi phải biết tên trạng thái đích, còn ở State pattern thì chỉ cần gọi `ship()`.

## Khi nào xem lại

- Trạng thái có dữ liệu riêng, ví dụ mã vận đơn của `SHIPPING`, lý do và ngày hủy của `CANCELLED`: xem lại C.
- Mỗi trạng thái có cách xử lý dài và khác nhau cho cùng một hành động: xem lại A.
