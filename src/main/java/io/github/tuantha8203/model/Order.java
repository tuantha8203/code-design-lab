package io.github.tuantha8203.model;

import java.time.LocalDate;
import java.util.List;

public record Order(
        long id, // Mã đơn hàng, 0 nghĩa là chưa lưu
        String customer,
        String status, // Trạng thái của đơn hàng
        List<AppliedCoupon> coupons, // Các mã đã áp, rỗng nếu không dùng mã
        ShippingMethod shippingMethod,
        PriceBreakdown price, // Tiền đã chốt lúc đặt hàng
        LocalDate createdOn,
        List<OrderLine> lines) {

    public Order {
        // Giữ bản sao không sửa được, để bên ngoài sửa list gốc thì đơn không đổi
        coupons = List.copyOf(coupons);
        lines = List.copyOf(lines);
    }

    // Trả về đơn mới mang id do database sinh ra, đơn cũ giữ nguyên
    public Order withId(long newId) {
        return new Order(newId, customer, status, coupons, shippingMethod, price, createdOn, lines);
    }
}
