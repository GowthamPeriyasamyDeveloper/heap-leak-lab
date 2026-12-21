package com.gowtham.heaplab.lab;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tuning knobs for the lab. Bigger payloads = faster OOM.
 *
 * @param reportSizeKb       size of each generated customer report (cache scenario)
 * @param auditSnapshotKb    size of each request snapshot kept in the ThreadLocal (threadlocal scenario)
 * @param fixedCacheMaxSize  maximum entries of the bounded cache (fixed profile only)
 */
@ConfigurationProperties(prefix = "lab")
public record LabProperties(int reportSizeKb, int auditSnapshotKb, int fixedCacheMaxSize) {

    public LabProperties {
        if (reportSizeKb <= 0) reportSizeKb = 100;
        if (auditSnapshotKb <= 0) auditSnapshotKb = 50;
        if (fixedCacheMaxSize <= 0) fixedCacheMaxSize = 200;
    }
}
