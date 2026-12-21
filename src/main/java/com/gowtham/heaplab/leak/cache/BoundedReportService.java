package com.gowtham.heaplab.leak.cache;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.gowtham.heaplab.lab.LabProperties;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;

/**
 * FIX for leak #1.
 * <ul>
 *   <li>The key is a record, so equals/hashCode are generated and the cache actually hits.</li>
 *   <li>Caffeine with a maximum size and expiry: memory use has a hard upper limit.</li>
 * </ul>
 */
@Service
@Profile("fixed")
public class BoundedReportService implements ReportService {

    /** A record gives correct equals() and hashCode() for free. */
    record Key(String customerId, LocalDate from, LocalDate to) {
    }

    private final ReportGenerator generator;
    private final Cache<Key, CustomerReport> cache;

    public BoundedReportService(ReportGenerator generator, LabProperties properties) {
        this.generator = generator;
        this.cache = Caffeine.newBuilder()
                .maximumSize(properties.fixedCacheMaxSize())
                .expireAfterWrite(Duration.ofMinutes(10))
                .build();
    }

    @Override
    public CustomerReport.ReportSummary getReport(String customerId, LocalDate from, LocalDate to) {
        Key key = new Key(customerId, from, to);
        CustomerReport cached = cache.getIfPresent(key);
        if (cached != null) {
            return cached.summary(true);
        }
        CustomerReport report = cache.get(key, k -> generator.generate(k.customerId(), k.from(), k.to()));
        return report.summary(false);
    }

    @Override
    public long cacheSize() {
        cache.cleanUp(); // apply pending evictions so the number shown is accurate
        return cache.estimatedSize();
    }
}
