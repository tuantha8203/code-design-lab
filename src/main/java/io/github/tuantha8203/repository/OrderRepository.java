package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.OrderLine;

import java.time.LocalDate;
import java.util.List;

public interface OrderRepository {

    // trả về id do database sinh ra
    long insert(Order order);

    void insertLine(long orderId, OrderLine line);

    Order findById(long id);

    // Đếm số lượng mã giảm đã sử dụng
    int countByCoupon(CouponCode couponCode);

    // Kiểm tra xem là customer này đã sài coupon này hay chưa. Bằng cách đếm nếu > 0 thì sài rồi
    int countByCustomerAndCoupon(String customer, CouponCode couponCode);

    void updateStatus(long id, String status);

    // trả về {số đơn, tổng tiền}
    long[] sumRevenueOn(LocalDate date);

    // mỗi phần tử là {sku, tổng số lượng}
    List<String[]> topProducts(int limit);

    // mỗi phần tử là {mã, số lượt, tổng tiền giảm}
    List<String[]> discountsByCoupon();

    List<Order> findAll();
}
