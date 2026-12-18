package io.github.tuantha8203.service;

import io.github.tuantha8203.repository.ReportQueries;

import java.util.Map;
import java.util.Optional;

// Xuất toàn bộ lịch sử đơn hàng, kể cả đơn đã hủy. Khác với ReportService, nơi đơn đã hủy không được tính
public class ExportService {

    private final ReportQueries reportQueries;
    private final Map<String, OrderExporter> exporters;

    // Khóa của exporters là tên định dạng, ví dụ csv
    public ExportService(ReportQueries reportQueries, Map<String, OrderExporter> exporters) {
        this.reportQueries = reportQueries;
        this.exporters = Map.copyOf(exporters);
    }

    // Rỗng nếu không có định dạng này
    public Optional<String> export(String format) {
        return Optional.ofNullable(exporters.get(format)).map(exporter -> exporter.export(reportQueries.findAll()));
    }
}
