package io.github.tuantha8203.service;

import io.github.tuantha8203.model.CouponCode;
import io.github.tuantha8203.model.CouponReport;
import io.github.tuantha8203.model.Money;
import io.github.tuantha8203.model.Order;
import io.github.tuantha8203.model.ProductSales;
import io.github.tuantha8203.model.Revenue;
import io.github.tuantha8203.repository.ReportQueries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReportServiceTest {

    // Số liệu có sẵn, để chỉ kiểm tra phần đổi thành chữ
    private record FixedNumbers(List<ProductSales> products, List<CouponReport> coupons) implements ReportQueries {

        @Override
        public Revenue sumRevenueOn(LocalDate date) {
            return new Revenue(2, new Money(830000));
        }

        @Override
        public List<ProductSales> topProducts(int limit) {
            return products;
        }

        @Override
        public List<CouponReport> discountsByCoupon() {
            return coupons;
        }

        @Override
        public List<Order> findAll() {
            return List.of();
        }
    }

    @Test
    @DisplayName("Mỗi số liệu một dòng, không có xuống dòng ở cuối")
    void printsOneLinePerItem() {
        ReportService reports = new ReportService(new FixedNumbers(
                List.of(new ProductSales("SKU1", 3), new ProductSales("SKU2", 1)),
                List.of(new CouponReport(new CouponCode("SALE10"), 2, new Money(80000)))));

        assertEquals("revenue 2026-06-15 orders=2 total=830000", reports.revenue(LocalDate.of(2026, 6, 15)));
        assertEquals("SKU1 qty=3\nSKU2 qty=1", reports.topProducts(5));
        assertEquals("SALE10 uses=2 discount=80000", reports.discounts());
    }

    @Test
    @DisplayName("Chưa có số liệu thì in ra chuỗi rỗng")
    void printsNothingWhenEmpty() {
        ReportService reports = new ReportService(new FixedNumbers(List.of(), List.of()));

        assertEquals("", reports.topProducts(5));
        assertEquals("", reports.discounts());
    }
}
