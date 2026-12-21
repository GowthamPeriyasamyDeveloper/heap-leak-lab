package com.gowtham.heaplab.leak.cache;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A generated report. {@code content} simulates the rendered report (PDF bytes, big JSON, ...).
 */
public record CustomerReport(String customerId, LocalDate from, LocalDate to, Instant generatedAt, byte[] content) {

    /** Short view returned to the client, so the HTTP response stays small. */
    public ReportSummary summary(boolean servedFromCache) {
        return new ReportSummary(customerId, from, to, generatedAt, content.length / 1024, servedFromCache);
    }

    public record ReportSummary(String customerId, LocalDate from, LocalDate to, Instant generatedAt,
                                int sizeKb, boolean servedFromCache) {
    }
}
