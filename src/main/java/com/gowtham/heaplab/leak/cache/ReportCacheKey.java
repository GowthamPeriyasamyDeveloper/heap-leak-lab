package com.gowtham.heaplab.leak.cache;

import java.time.LocalDate;

/**
 * BUG: a cache key class WITHOUT equals() and hashCode().
 *
 * <p>Object identity is used instead, so two keys with the same customer and dates are "different".
 * Every request misses the cache, builds a new report and adds a new entry. Nothing is ever removed.
 *
 * <p>In Eclipse MAT you will see thousands of ReportCacheKey objects with the SAME field values.
 * That is the clue.
 */
public class ReportCacheKey {

    private final String customerId;
    private final LocalDate from;
    private final LocalDate to;

    public ReportCacheKey(String customerId, LocalDate from, LocalDate to) {
        this.customerId = customerId;
        this.from = from;
        this.to = to;
    }

    public String getCustomerId() {
        return customerId;
    }

    public LocalDate getFrom() {
        return from;
    }

    public LocalDate getTo() {
        return to;
    }

    // equals() and hashCode() are intentionally missing.
}
