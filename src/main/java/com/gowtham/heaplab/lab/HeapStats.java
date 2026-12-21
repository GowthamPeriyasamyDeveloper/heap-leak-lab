package com.gowtham.heaplab.lab;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;

/** Snapshot of the JVM heap, in megabytes. */
public record HeapStats(long usedMb, long committedMb, long maxMb, int usedPercent) {

    private static final long MB = 1024 * 1024;

    public static HeapStats now() {
        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        long max = heap.getMax() > 0 ? heap.getMax() : heap.getCommitted();
        return new HeapStats(
                heap.getUsed() / MB,
                heap.getCommitted() / MB,
                max / MB,
                (int) (heap.getUsed() * 100 / max));
    }
}
