package com.gowtham.heaplab.leak.threadlocal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Holds audit entries for the request that is running on the current thread.
 *
 * <p>Tomcat request threads live for the whole life of the application and are reused.
 * Whatever you put in a ThreadLocal stays reachable from that thread until you call {@link #clear()}.
 */
public final class RequestAuditContext {

    private static final ThreadLocal<List<AuditEntry>> ENTRIES = ThreadLocal.withInitial(ArrayList::new);

    /** Only for the lab status page: how many entries are currently held across all threads. */
    private static final AtomicLong LIVE_ENTRIES = new AtomicLong();

    private RequestAuditContext() {
    }

    public static void add(AuditEntry entry) {
        ENTRIES.get().add(entry);
        LIVE_ENTRIES.incrementAndGet();
    }

    public static List<AuditEntry> currentEntries() {
        return Collections.unmodifiableList(ENTRIES.get());
    }

    /** Must be called at the end of every request. */
    public static void clear() {
        LIVE_ENTRIES.addAndGet(-ENTRIES.get().size());
        ENTRIES.remove();
    }

    public static long liveEntries() {
        return LIVE_ENTRIES.get();
    }
}
