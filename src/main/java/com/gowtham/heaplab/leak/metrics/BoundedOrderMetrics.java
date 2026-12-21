package com.gowtham.heaplab.leak.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * FIX for leak #3: only use tags with a small, known set of values (channel: WEB, MOBILE, API ...).
 * IDs belong in logs and traces, not in metric tags.
 */
@Component
@Profile("fixed")
public class BoundedOrderMetrics implements OrderMetrics {

    private final MeterRegistry registry;

    public BoundedOrderMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void recordOrder(String orderId, String customerId, String channel, Duration processingTime) {
        registry.counter(METRIC_PREFIX + ".placed", "channel", channel).increment();

        Timer.builder(METRIC_PREFIX + ".processing")
                .tag("channel", channel)
                .register(registry)
                .record(processingTime);
    }

    @Override
    public long meterCount() {
        return registry.getMeters().stream()
                .filter(m -> m.getId().getName().startsWith(METRIC_PREFIX))
                .count();
    }
}
