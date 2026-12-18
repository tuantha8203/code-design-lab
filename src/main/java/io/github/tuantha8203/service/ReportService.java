package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.ReportQueries;

import java.time.LocalDate;
import java.util.List;

public class ReportService {

    private final ReportQueries reportQueries;

    public ReportService(ReportQueries reportQueries) {
        this.reportQueries = reportQueries;
    }

    public String revenue(LocalDate date) {
        long[] result = reportQueries.sumRevenueOn(date);
        return "revenue " + date + " orders=" + result[0] + " total=" + result[1];
    }

    public String topProducts(int limit) {
        List<String[]> rows = reportQueries.topProducts(limit);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(rows.get(i)[0]).append(" qty=").append(rows.get(i)[1]);
        }
        return sb.toString();
    }

    public String discounts() {
        List<String[]> rows = reportQueries.discountsByCoupon();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) {
                sb.append("\n");
            }
            sb.append(rows.get(i)[0])
                    .append(" uses=").append(rows.get(i)[1])
                    .append(" discount=").append(rows.get(i)[2]);
        }
        return sb.toString();
    }
}
