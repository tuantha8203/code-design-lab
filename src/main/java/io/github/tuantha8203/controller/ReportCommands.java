package io.github.tuantha8203.controller;

import io.github.tuantha8203.service.ExportService;
import io.github.tuantha8203.service.ReportService;

import java.time.LocalDate;

public class ReportCommands implements CommandGroup {

    private final ReportService reportService;
    private final ExportService exportService;

    public ReportCommands(ReportService reportService, ExportService exportService) {
        this.reportService = reportService;
        this.exportService = exportService;
    }

    @Override
    public String run(String[] parts) {
        if (parts[1].equals("revenue")) {
            return reportService.revenue(LocalDate.parse(parts[2]));
        }
        if (parts[1].equals("top-products")) {
            return reportService.topProducts(Integer.parseInt(parts[2]));
        }
        if (parts[1].equals("discounts")) {
            return reportService.discounts();
        }
        if (parts[1].equals("export")) {
            return exportService.export(parts[2]).orElse(UNKNOWN_COMMAND);
        }
        return UNKNOWN_COMMAND;
    }
}
