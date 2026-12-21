package com.gowtham.heaplab.leak.metrics;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Scenario 3: simulate a batch of orders. Each order records metrics.
 * In LEAKY mode every order creates new meters that are never removed.
 *
 * <pre>curl -X POST "http://localhost:8080/api/orders/simulate?count=1000"</pre>
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final List<String> CHANNELS = List.of("WEB", "MOBILE", "API", "STORE");

    private final OrderMetrics orderMetrics;

    public OrderController(OrderMetrics orderMetrics) {
        this.orderMetrics = orderMetrics;
    }

    @PostMapping("/simulate")
    public Map<String, Object> simulate(@RequestParam(defaultValue = "1000") int count) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int safeCount = Math.min(Math.max(count, 1), 50_000);
        for (int i = 0; i < safeCount; i++) {
            String orderId = UUID.randomUUID().toString();
            String customerId = "C-" + random.nextInt(100_000);
            String channel = CHANNELS.get(random.nextInt(CHANNELS.size()));
            orderMetrics.recordOrder(orderId, customerId, channel, Duration.ofMillis(random.nextLong(5, 500)));
        }
        return Map.of("ordersSimulated", safeCount, "registeredOrderMeters", orderMetrics.meterCount());
    }
}
