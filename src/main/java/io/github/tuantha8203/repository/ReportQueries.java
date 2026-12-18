package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.Order;

import java.time.LocalDate;
import java.util.List;

// Số liệu cho báo cáo admin, chỉ đọc
public interface ReportQueries {

    // trả về {số đơn, tổng tiền}
    long[] sumRevenueOn(LocalDate date);

    // mỗi phần tử là {sku, tổng số lượng}
    List<String[]> topProducts(int limit);

    // mỗi phần tử là {mã, số lượt, tổng tiền giảm}
    List<String[]> discountsByCoupon();

    List<Order> findAll();
}
