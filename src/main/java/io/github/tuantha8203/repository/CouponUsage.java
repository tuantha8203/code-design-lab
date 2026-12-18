package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.CouponCode;

// Mã giảm giá đã được dùng bao nhiêu lượt. Phần tính giá chỉ cần biết chừng này về đơn hàng
public interface CouponUsage {

    // Đếm số lượng mã giảm đã sử dụng
    int countByCoupon(CouponCode couponCode);

    // Kiểm tra xem là customer này đã sài coupon này hay chưa. Bằng cách đếm nếu > 0 thì sài rồi
    int countByCustomerAndCoupon(String customer, CouponCode couponCode);
}
