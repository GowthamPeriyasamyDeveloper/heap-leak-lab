package com.gowtham.heaplab.leak.cache;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/**
 * Scenario 1: call the same report again and again. It should be cached once,
 * but in LEAKY mode every call adds a new ~100 KB entry.
 *
 * <pre>curl "http://localhost:8080/api/reports/C-1001?from=2026-01-01&amp;to=2026-03-31"</pre>
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/{customerId}")
    public CustomerReport.ReportSummary getReport(
            @PathVariable String customerId,
            @RequestParam(defaultValue = "2026-01-01") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(defaultValue = "2026-03-31") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.getReport(customerId, from, to);
    }
}
