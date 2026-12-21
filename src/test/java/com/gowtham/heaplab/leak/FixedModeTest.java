package com.gowtham.heaplab.leak;

import com.gowtham.heaplab.leak.cache.ReportService;
import com.gowtham.heaplab.leak.metrics.OrderMetrics;
import com.gowtham.heaplab.leak.threadlocal.RequestAuditContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Proves that the "fixed" profile keeps memory bounded. */
@SpringBootTest(properties = {"lab.report-size-kb=1", "lab.audit-snapshot-kb=1", "lab.fixed-cache-max-size=5"})
@AutoConfigureMockMvc
@ActiveProfiles("fixed")
class FixedModeTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    ReportService reportService;
    @Autowired
    OrderMetrics orderMetrics;

    @Test
    void sameReportIsServedFromCache() throws Exception {
        mvc.perform(get("/api/reports/C-1")).andExpect(jsonPath("$.servedFromCache").value(false));
        mvc.perform(get("/api/reports/C-1")).andExpect(jsonPath("$.servedFromCache").value(true));
    }

    @Test
    void cacheNeverExceedsMaximumSize() throws Exception {
        for (int i = 0; i < 50; i++) {
            mvc.perform(get("/api/reports/C-" + i)).andExpect(status().isOk());
        }
        assertThat(reportService.cacheSize()).isLessThanOrEqualTo(5);
    }

    @Test
    void threadLocalIsClearedAfterRequest() throws Exception {
        mvc.perform(get("/api/audit/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entriesHeldByThisThread").value(1));
        assertThat(RequestAuditContext.currentEntries()).isEmpty();
    }

    @Test
    void meterCountStaysSmall() throws Exception {
        mvc.perform(post("/api/orders/simulate").param("count", "500")).andExpect(status().isOk());
        assertThat(orderMetrics.meterCount()).isLessThanOrEqualTo(8); // 4 channels x (counter + timer)
    }
}
