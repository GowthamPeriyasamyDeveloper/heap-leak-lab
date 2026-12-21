package com.gowtham.heaplab.leak.cache;

import java.time.LocalDate;

public interface ReportService {

    CustomerReport.ReportSummary getReport(String customerId, LocalDate from, LocalDate to);

    long cacheSize();
}
