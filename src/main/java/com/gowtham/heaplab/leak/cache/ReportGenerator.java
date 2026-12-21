package com.gowtham.heaplab.leak.cache;

import com.gowtham.heaplab.lab.LabProperties;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;

/** Simulates an expensive report build. This is the work the cache is supposed to save. */
@Component
public class ReportGenerator {

    private final LabProperties properties;

    public ReportGenerator(LabProperties properties) {
        this.properties = properties;
    }

    public CustomerReport generate(String customerId, LocalDate from, LocalDate to) {
        byte[] content = new byte[properties.reportSizeKb() * 1024];
        ThreadLocalRandom.current().nextBytes(content);
        return new CustomerReport(customerId, from, to, Instant.now(), content);
    }
}
