package com.gowtham.heaplab.leak.metrics;

import java.time.Duration;

public interface OrderMetrics {

    String METRIC_PREFIX = "lab.orders";

    void recordOrder(String orderId, String customerId, String channel, Duration processingTime);

    long meterCount();
}
