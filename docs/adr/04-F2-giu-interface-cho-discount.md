# ADR 04. Giữ interface cho các loại mã giảm giá

> **Plan:** [F2. Mở rộng theo kiểu hay theo thao tác](../plans/11-F2-mo-rong-theo-kieu-hay-theo-thao-tac.md) · **Ngày:** 2026-12-18 · **Trạng thái:** chấp nhận

## Bối cảnh

Sau S2 và P1, mỗi loại mã là một class cài `interface Discount`, với một thao tác là `apply`. Thêm loại mã thì rẻ, nhưng thêm
một thao tác cho mọi loại thì phải sửa mọi class.

## Các phương án

So sánh trong `ExtensionStylesTest`. Số trong bảng là số chỗ phải sửa trong code cũ.

| | Thêm loại mã `PerItem` | Thêm thao tác `describe` |
|---|---|---|
| OOP: interface, mỗi loại một class | 0 | 5 (interface và 4 class) |
| FP: `sealed interface`, mỗi thao tác một hàm | 3 (`permits` và 2 `switch`) | 0 |

Không tính dòng đăng ký trong `DiscountFactory`, vì cả hai phương án đều cần khi thêm loại.

Làm thiếu thì cả hai phương án đều không biên dịch được. Ngoại lệ: `switch` có nhánh `default` thì compiler không nhắc nữa.

## Quyết định

Giữ **OOP**. Code thật không đổi.

Lý do: thứ hay tăng ở đây là loại mã. CR1 đã thêm 2 loại, còn thao tác khác nhau theo loại vẫn chỉ có `apply`.

## Cái giá

- Thêm một thao tác cho mọi loại phải sửa interface và tất cả các class, hiện là 5 chỗ.
- `Discount` là interface mở: không có chỗ nào trong code liệt kê đủ các loại, ngoài `DiscountFactory`.

## Khi nào xem lại

- Có từ hai thao tác mới trở lên khác nhau theo loại mã, ví dụ in mô tả và xuất JSON, trong khi danh sách loại đã ổn định.
