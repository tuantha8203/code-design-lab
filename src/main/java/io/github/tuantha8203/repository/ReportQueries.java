package io.github.tuantha8203.repository;

import io.github.tuantha8203.model.CouponReport;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.ProductSales;
import io.github.tuantha8203.model.Revenue;

import java.time.LocalDate;
import java.util.List;

// Số liệu cho báo cáo admin, chỉ đọc
public interface ReportQueries {

    Revenue sumRevenueOn(LocalDate date);

    // Bán nhiều xếp trước, bằng nhau thì xếp theo SKU
    List<ProductSales> topProducts(int limit);

    // Xếp theo mã
    List<CouponReport> discountsByCoupon();

    List<Order> findAll();
}
