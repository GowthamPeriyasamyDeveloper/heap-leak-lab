package com.gowtham.heaplab.leak.cache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LEAK #1 - unbounded cache.
 *
 * <p>Two bugs that often appear together in real code:
 * <ol>
 *   <li>A home-made cache (a static Map) with no size limit and no expiry.</li>
 *   <li>A key without equals/hashCode, so the cache never hits and grows on every call.</li>
 * </ol>
 * Because the map is static, it is a GC root: nothing in it can ever be collected.
 */
@Service
@Profile("!fixed")
public class LeakyReportService implements ReportService {

    private static final Logger log = LoggerFactory.getLogger(LeakyReportService.class);

    private static final Map<ReportCacheKey, CustomerReport> REPORT_CACHE = new ConcurrentHashMap<>();

    private final ReportGenerator generator;

    public LeakyReportService(ReportGenerator generator) {
        this.generator = generator;
    }

    @Override
    public CustomerReport.ReportSummary getReport(String customerId, LocalDate from, LocalDate to) {
        ReportCacheKey key = new ReportCacheKey(customerId, from, to);

        CustomerReport cached = REPORT_CACHE.get(key);   // never found: new key object every time
        if (cached != null) {
            return cached.summary(true);
        }

        CustomerReport report = generator.generate(customerId, from, to);
        REPORT_CACHE.put(key, report);
        log.debug("Cached report for {} (cache size now {})", customerId, REPORT_CACHE.size());
        return report.summary(false);
    }

    @Override
    public long cacheSize() {
        return REPORT_CACHE.size();
    }
}
