package com.gowtham.heaplab.leak.threadlocal;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.filter.OncePerRequestFilter;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Shared logic of the leaky and the safe audit filter. Only /api/audit/** requests are audited. */
abstract class AuditFilterSupport extends OncePerRequestFilter {

    private final int snapshotBytes;

    protected AuditFilterSupport(int snapshotKb) {
        this.snapshotBytes = snapshotKb * 1024;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/audit");
    }

    protected AuditEntry newEntry(HttpServletRequest request) {
        byte[] snapshot = new byte[snapshotBytes];
        ThreadLocalRandom.current().nextBytes(snapshot);
        return new AuditEntry(UUID.randomUUID().toString(), request.getMethod(),
                request.getRequestURI(), Instant.now(), snapshot);
    }
}
