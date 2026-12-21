package com.gowtham.heaplab.leak.threadlocal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Scenario 2: every call is audited by the filter.
 * In LEAKY mode the number of entries held by the serving thread keeps going up.
 *
 * <pre>curl http://localhost:8080/api/audit/ping</pre>
 */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    @GetMapping("/ping")
    public Map<String, Object> ping() {
        return Map.of(
                "thread", Thread.currentThread().getName(),
                "entriesHeldByThisThread", RequestAuditContext.currentEntries().size(),
                "entriesHeldByAllThreads", RequestAuditContext.liveEntries());
    }
}
