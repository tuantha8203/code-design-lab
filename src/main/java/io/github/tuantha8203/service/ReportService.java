package io.github.tuantha8203.service;

import io.github.tuantha8203.model.Revenue;
import io.github.tuantha8203.repository.ReportQueries;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

// Số liệu do SQL tính sẵn, ở đây chỉ đổi thành chữ. Vì sao không tính bằng stream: ADR 07
public class ReportService {

    private final ReportQueries reportQueries;

    public ReportService(ReportQueries reportQueries) {
        this.reportQueries = reportQueries;
    }

    public String revenue(LocalDate date) {
        Revenue revenue = reportQueries.sumRevenueOn(date);
        return "revenue " + date + " orders=" + revenue.orders() + " total=" + revenue.total().amount();
    }

    public String topProducts(int limit) {
        return lines(reportQueries.topProducts(limit), product -> product.sku() + " qty=" + product.quantity());
    }

    public String discounts() {
        return lines(reportQueries.discountsByCoupon(),
                usage -> usage.code().value() + " uses=" + usage.uses() + " discount=" + usage.discount().amount());
    }

    private static <T> String lines(List<T> items, Function<T, String> toLine) {
        return items.stream().map(toLine).collect(Collectors.joining("\n"));
    }
}
