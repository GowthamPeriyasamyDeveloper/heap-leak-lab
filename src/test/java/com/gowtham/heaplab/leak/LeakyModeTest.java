package com.gowtham.heaplab.leak;

import com.gowtham.heaplab.leak.cache.ReportService;
import com.gowtham.heaplab.leak.metrics.OrderMetrics;
import com.gowtham.heaplab.leak.threadlocal.RequestAuditContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Proves that the default (leaky) beans really leak. Small payloads keep the test fast. */
@SpringBootTest(properties = {"lab.report-size-kb=1", "lab.audit-snapshot-kb=1"})
@AutoConfigureMockMvc
class LeakyModeTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ReportService reportService;
    @Autowired
    OrderMetrics orderMetrics;

    @Test
    void sameReportRequestedThreeTimesIsCachedThreeTimes() throws Exception {
        long before = reportService.cacheSize();
        for (int i = 0; i < 3; i++) {
            mvc.perform(get("/api/reports/C-1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.servedFromCache").value(false));
        }
        assertThat(reportService.cacheSize()).isEqualTo(before + 3);
    }

    @Test
    void threadLocalKeepsEntriesAfterRequestEnds() throws Exception {
        long before = RequestAuditContext.liveEntries();
        mvc.perform(get("/api/audit/ping")).andExpect(status().isOk());
        mvc.perform(get("/api/audit/ping")).andExpect(status().isOk());
        assertThat(RequestAuditContext.liveEntries()).isEqualTo(before + 2);
        RequestAuditContext.clear(); // tidy up the test thread
    }

    @Test
    void everyOrderCreatesNewMeters() throws Exception {
        mvc.perform(post("/api/orders/simulate").param("count", "500")).andExpect(status().isOk());
        assertThat(orderMetrics.meterCount()).isGreaterThanOrEqualTo(1000); // counter + timer per order
    }
}
