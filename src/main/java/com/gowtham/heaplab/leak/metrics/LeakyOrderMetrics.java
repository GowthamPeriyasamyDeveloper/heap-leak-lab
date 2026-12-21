package com.gowtham.heaplab.leak.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * LEAK #3 - high-cardinality metric tags.
 *
 * <p>Micrometer creates one meter per unique combination of name + tags, and keeps it in the
 * MeterRegistry forever. Tagging with orderId (unique per order) means a new Counter and a new
 * Timer for every single order. It looks harmless in code review and is a very common real leak.
 *
 * <p>In Eclipse MAT: the dominator tree shows SimpleMeterRegistry holding a huge map of
 * Meter.Id -> CumulativeCounter / CumulativeTimer objects, each with a different orderId tag.
 */
@Component
@Profile("!fixed")
public class LeakyOrderMetrics implements OrderMetrics {

    private final MeterRegistry registry;

    public LeakyOrderMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    @Override
    public void recordOrder(String orderId, String customerId, String channel, Duration processingTime) {
        registry.counter(METRIC_PREFIX + ".placed",
                        "orderId", orderId,          // BUG: unbounded tag value
                        "customerId", customerId,    // BUG: unbounded tag value
                        "channel", channel)
                .increment();

        Timer.builder(METRIC_PREFIX + ".processing")
                .tag("orderId", orderId)             // BUG: unbounded tag value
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
