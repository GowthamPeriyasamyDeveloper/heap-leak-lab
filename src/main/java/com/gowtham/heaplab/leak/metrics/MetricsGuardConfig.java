package com.gowtham.heaplab.leak.metrics;

import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * Safety net (fixed profile): even if someone adds a high-cardinality tag later,
 * Micrometer stops creating new meters after 50 distinct "channel" values.
 * Spring Boot applies every MeterFilter bean to the auto-configured registry.
 */
@Configuration(proxyBeanMethods = false)
@Profile("fixed")
public class MetricsGuardConfig {

    @Bean
    MeterFilter orderChannelCardinalityLimit() {
        return MeterFilter.maximumAllowableTags(OrderMetrics.METRIC_PREFIX, "channel", 50, MeterFilter.deny());
    }
}
