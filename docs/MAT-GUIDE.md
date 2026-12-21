# Eclipse MAT Guide for the Heap Leak Lab

This guide walks you through analysing the heap dumps from each scenario. Do one scenario at a time: restart the app between scenarios, so each dump shows only one leak.

---

## 0. Setup

1. Download Eclipse Memory Analyzer: https://eclipse.dev/mat/downloads.php
2. The dumps from this lab are around 256 MB, so MAT's default memory is enough. For bigger dumps, raise `-Xmx` in `MemoryAnalyzer.ini` (for example `-Xmx4g`).
3. *File > Open Heap Dump* and pick the `.hprof` file from `dumps/`.
4. MAT parses the dump (creates `.index` files next to it, which are git-ignored) and offers the **Leak Suspects Report**. Click *Finish*.

## The five MAT tools you will use

| Tool | Where | What it answers |
|------|-------|-----------------|
| **Leak Suspects** | Opens automatically, or *Reports > Leak Suspects* | "Which object is holding most of the heap?" |
| **Histogram** | Toolbar icon (bar chart) | "Which classes have the most instances / bytes?" |
| **Dominator Tree** | Toolbar icon (tree) | "Which objects keep the most memory alive?" (retained size) |
| **Path to GC Roots** | Right-click an object > *Path To GC Roots > exclude weak/soft references* | "Why can't the GC free this object?" |
| **Compare** | Histogram of dump 2 > *Compare to another Heap Dump* | "What grew between two dumps?" |

**Shallow size vs retained size:** shallow = the object itself. Retained = everything that would be freed if this object were gone. Leaks are found by **retained size**.

---

## Scenario 1: Unbounded cache (`cache`)

### Reproduce
```bash
mvn spring-boot:run
./scripts/load-test.sh cache
```
Watch `cacheEntries` in the status output. It keeps growing, even though the script asks for the **same** report every time.

### What MAT shows
1. **Leak Suspects:** one big suspect, something like
   *"The class `com.gowtham.heaplab.leak.cache.LeakyReportService` ... occupies 2xx MB (9x%)"*.
   The memory is held by a **static field**. Static fields are GC roots, so nothing in them is ever freed.
2. **Dominator Tree:** expand it:
   `class LeakyReportService` → `REPORT_CACHE` (`ConcurrentHashMap`) → `Node[]` → many `CustomerReport` → `byte[]` (~100 KB each).
3. **Histogram:** `byte[]` is at the top by size. Type `ReportCacheKey` in the filter row: there are thousands of instances.

### Find the real bug (the important part)
Why does a cache for the **same** customer have thousands of entries?
1. In the Histogram, right-click `ReportCacheKey` > *Java Basics > Group By Value* and choose the field `customerId`.
2. You see **one value (`C-1001`) with thousands of objects.** Same customer, same dates, thousands of keys.
3. Conclusion: the key class has no `equals()`/`hashCode()`, so every lookup misses.

You can also use OQL (toolbar icon "OQL"):
```sql
SELECT k.customerId.toString(), k.from, k.to FROM com.gowtham.heaplab.leak.cache.ReportCacheKey k
```

### Fix
`BoundedReportService`: a `record` key (correct equals/hashCode) and a Caffeine cache with `maximumSize` and `expireAfterWrite`.

---

## Scenario 2: ThreadLocal leak (`threadlocal`)

### Reproduce
```bash
mvn spring-boot:run
./scripts/load-test.sh threadlocal
```
`auditEntriesHeldInThreadLocals` keeps rising. Calling `/api/audit/ping` shows which Tomcat thread served you and how much that thread is holding.

### What MAT shows
1. **Leak Suspects:** suspects point at **`java.lang.Thread`** objects named `http-nio-8080-exec-1`, `-2`, ... Each one retains many MB.
   (Tip: *Thread Overview* from the toolbar lists all threads with their retained heap.)
2. **Dominator Tree:** sort by *Retained Heap*. The top entries are Tomcat worker threads. Expand one:
   `Thread` → `threadLocals` (`ThreadLocal$ThreadLocalMap`) → `table` → `Entry` → `value` (`ArrayList`) → many `AuditEntry` → `byte[]`.
3. **Path to GC Roots** on one `AuditEntry`: the chain ends at a **live thread**. The thread is alive forever (thread pool), so the entries are never freed.

### Why it is a leak
Tomcat reuses its threads. A `ThreadLocal` value lives as long as the thread, unless you call `remove()`. The filter adds an entry on every request and never clears the list.

### Fix
`SafeAuditFilter`: `RequestAuditContext.clear()` (which calls `ThreadLocal.remove()`) in a `finally` block, so it also runs when the request throws an exception.

---

## Scenario 3: High-cardinality metrics (`metrics`)

### Reproduce
```bash
mvn spring-boot:run
./scripts/load-test.sh metrics
```
`registeredMeters` grows by ~2,000 on every request. You can also see it in Actuator:
`http://localhost:8080/actuator/metrics/lab.orders.placed` (look at the `orderId` tag values).

### What MAT shows
1. **Leak Suspects:** the suspect is the Micrometer registry (`SimpleMeterRegistry`) and its internal map of meters.
2. **Dominator Tree:** `SimpleMeterRegistry` → meter map → hundreds of thousands of `Meter.Id` / `CumulativeCounter` / `CumulativeTimer` objects.
3. **Histogram:** no single huge object. Instead, **lots of small objects**: `Meter$Id`, `ImmutableTag`, `Tags`, `String`, `byte[]`. This "death by a million small objects" pattern is typical of cardinality leaks.
4. Use OQL to look at the tag values:
   ```sql
   SELECT t.key.toString(), t.value.toString() FROM io.micrometer.core.instrument.ImmutableTag t WHERE t.key.toString() = "orderId"
   ```
   Every row has a different `orderId`. That is the bug.

### Why it is a leak
Micrometer creates one meter for each unique name + tag combination and keeps it in the registry for the life of the app. An ID-like tag (orderId, userId, full URL with IDs) means unlimited meters. In real systems this also overloads Prometheus.

### Fix
`BoundedOrderMetrics`: only tags with a small, known set of values (`channel`). `MetricsGuardConfig` adds a `MeterFilter.maximumAllowableTags(...)` safety net. IDs belong in logs and traces, not in metric tags.

---

## Comparing two dumps (the "slow leak over days" technique)

In production a leak can take days, and the OOM dump alone can be confusing. Two dumps taken some time apart show **what is growing**:

1. Take dump A early: `./scripts/heap-dump.sh early`
2. Let the load run for a few minutes, then take dump B: `./scripts/heap-dump.sh later`
3. Open both in MAT.
4. In dump B, open the **Histogram**, then click *Compare to another Heap Dump* (toolbar) and select dump A.
5. Sort by the *Objects* or *Shallow Heap* difference. The classes that grew the most point at the leak (`CustomerReport`, `AuditEntry` or `Meter$Id`).

Note: `jcmd ... GC.heap_dump` runs a full GC first by default, so the dump contains only live (reachable) objects. That makes the comparison clean.

---

## Checklist after each scenario

- [ ] Did the after-GC heap (`POST /api/lab/gc`) keep rising?
- [ ] Which object did Leak Suspects point to?
- [ ] What is the path to the GC root (static field, thread, registry)?
- [ ] Which line of code caused it?
- [ ] With `--spring.profiles.active=fixed`, does the heap stay flat under the same load?
