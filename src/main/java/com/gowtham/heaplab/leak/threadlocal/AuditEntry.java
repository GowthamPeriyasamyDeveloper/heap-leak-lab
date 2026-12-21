package com.gowtham.heaplab.leak.threadlocal;

import java.time.Instant;

/**
 * One audit record. {@code requestSnapshot} simulates a copy of headers/body kept for auditing.
 */
public record AuditEntry(String requestId, String method, String uri, Instant receivedAt, byte[] requestSnapshot) {
}
