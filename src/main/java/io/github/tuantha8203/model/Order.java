package io.github.tuantha8203.model;

import java.time.LocalDate;
import java.util.List;

public record Order(
        long id, // Mã đơn hàng, 0 nghĩa là chưa lưu
        String customer,
        String status, // Trạng thái của đơn hàng
        List<AppliedCoupon> coupons, // Các mã đã áp, rỗng nếu không dùng mã
        Money subtotal, // Số tiền của đơn hàng trước khi sử dụng mã giảm giá
        Money discount, // Số tiền giảm giá nếu có sài mã giảm giá
        Money shipping, // Số tiền ship
        Money total, // total = subtotal - discount + shipping
        LocalDate createdOn,
        List<OrderLine> lines) {

    public Order {
        // Giữ bản sao không sửa được, để bên ngoài sửa list gốc thì đơn không đổi
        coupons = List.copyOf(coupons);
        lines = List.copyOf(lines);
    }

    // Trả về đơn mới mang id do database sinh ra, đơn cũ giữ nguyên
    public Order withId(long newId) {
        return new Order(newId, customer, status, coupons, subtotal, discount, shipping, total, createdOn, lines);
    }
}
