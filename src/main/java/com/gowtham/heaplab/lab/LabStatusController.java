package com.gowtham.heaplab.lab;

import com.gowtham.heaplab.leak.cache.ReportService;
import com.gowtham.heaplab.leak.metrics.OrderMetrics;
import com.gowtham.heaplab.leak.threadlocal.RequestAuditContext;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shows how much memory each scenario is holding, so you can watch the leak grow.
 */
@RestController
@RequestMapping("/api/lab")
public class LabStatusController {

    private final ReportService reportService;
    private final OrderMetrics orderMetrics;
    private final Environment environment;

    public LabStatusController(ReportService reportService, OrderMetrics orderMetrics, Environment environment) {
        this.reportService = reportService;
        this.orderMetrics = orderMetrics;
        this.environment = environment;
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("mode", isFixed() ? "FIXED" : "LEAKY");
        body.put("heap", HeapStats.now());
        body.put("cacheEntries", reportService.cacheSize());
        body.put("auditEntriesHeldInThreadLocals", RequestAuditContext.liveEntries());
        body.put("registeredMeters", orderMetrics.meterCount());
        return body;
    }

    /**
     * Asks the JVM for a full GC, then returns the status.
     * "Heap used after GC" is the number that matters: if it keeps rising, you have a leak.
     */
    @PostMapping("/gc")
    public Map<String, Object> gcAndStatus() {
        System.gc();
        return status();
    }

    private boolean isFixed() {
        return Arrays.asList(environment.getActiveProfiles()).contains("fixed");
    }
}
