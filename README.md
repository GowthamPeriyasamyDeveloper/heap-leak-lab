# Heap Leak Lab

A small Spring Boot 3 project for practising one of the most common production problems: **the heap grows slowly until the app crashes with `java.lang.OutOfMemoryError: Java heap space`**.

The app contains **three realistic memory leaks** that you trigger over HTTP. You watch the heap grow, let the JVM write a heap dump, and then find the root cause with **Eclipse Memory Analyzer (MAT)**. A `fixed` Spring profile swaps every leak for the corrected code, so you can compare a leaking heap with a healthy one.

> Built for interview preparation: *"Heap usage grows slowly for days until an OOM. How do you investigate?"*

---

## The three leaks

| # | Scenario | The bug | The fix (`fixed` profile) | What you see in MAT |
|---|----------|---------|---------------------------|---------------------|
| 1 | `cache` | Home-made static `ConcurrentHashMap` cache with no size limit, and a key class **without `equals()`/`hashCode()`**, so it never hits and grows on every call | Record key + Caffeine cache with `maximumSize` and expiry | A static field on `LeakyReportService` holding ~all of the heap; thousands of `ReportCacheKey` objects with identical values |
| 2 | `threadlocal` | A filter stores audit data in a `ThreadLocal` and **never calls `remove()`**. Tomcat threads are reused forever | `clear()` in a `finally` block | `http-nio-8080-exec-*` threads holding memory through `threadLocals` |
| 3 | `metrics` | Micrometer counter/timer tagged with **`orderId`** (high cardinality): one new meter per order, kept forever | Only low-cardinality tags (`channel`) + a `MeterFilter` guard | The `MeterRegistry` holding a huge map of meters, each with a different `orderId` tag |

---

## Tech stack

- Java 17, Spring Boot 3.5, Maven
- Spring Web, Spring Boot Actuator, Micrometer, Caffeine
- Optional: Docker
- Analysis tool: [Eclipse Memory Analyzer (MAT)](https://eclipse.dev/mat/downloads.php)

---

## Project structure

```
heap-leak-lab/
├── pom.xml
├── Dockerfile
├── README.md
├── docs/
│   └── MAT-GUIDE.md                  # step-by-step analysis guide for each leak
├── scripts/
│   ├── load-test.sh                  # steady traffic for one scenario (Linux/macOS/Git Bash)
│   ├── load-test.ps1                 # same for Windows PowerShell
│   └── heap-dump.sh                  # take a heap dump with jcmd before the crash
├── dumps/                            # heap dumps are written here (git-ignored)
├── logs/                             # gc.log is written here (git-ignored)
└── src/
    ├── main/java/com/gowtham/heaplab/
    │   ├── HeapLeakLabApplication.java
    │   ├── lab/                      # status endpoint, heap stats, lab properties
    │   └── leak/
    │       ├── cache/                # leak 1: LeakyReportService vs BoundedReportService
    │       ├── threadlocal/          # leak 2: LeakyAuditFilter vs SafeAuditFilter
    │       └── metrics/              # leak 3: LeakyOrderMetrics vs BoundedOrderMetrics
    ├── main/resources/
    │   ├── application.yml
    │   └── application-fixed.yml
    └── test/java/com/gowtham/heaplab/leak/
        ├── LeakyModeTest.java        # proves each leak exists
        └── FixedModeTest.java        # proves each fix keeps memory bounded
```

Each leak lives in its own package with an interface, a leaky implementation (`@Profile("!fixed")`) and a fixed implementation (`@Profile("fixed")`).

---

## Quick start

### 1. Build and run the tests

```bash
mvn clean verify
```

### 2. Start the app with a small heap

```bash
mvn spring-boot:run
```

`pom.xml` already passes these JVM flags (property `lab.jvm.args`):

```
-Xms128m -Xmx256m
-XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=./dumps/
-Xlog:gc:file=./logs/gc.log:time,uptime,level,tags
```

Running from **IntelliJ / Eclipse** instead? Run `HeapLeakLabApplication` and add the same flags to *VM options*. Keep the working directory as the project root, so `./dumps/` exists.

### 3. Check the status

```bash
curl http://localhost:8080/api/lab/status
```

```json
{
  "mode": "LEAKY",
  "heap": { "usedMb": 42, "committedMb": 128, "maxMb": 256, "usedPercent": 16 },
  "cacheEntries": 0,
  "auditEntriesHeldInThreadLocals": 0,
  "registeredMeters": 0
}
```

### 4. Start a leak (one at a time is easiest to analyse)

```bash
./scripts/load-test.sh cache          # or: threadlocal | metrics
```

Windows PowerShell:

```powershell
.\scripts\load-test.ps1 -Scenario cache
```

Watch `usedMb` climb. Every few minutes, run a GC and look at the number again:

```bash
curl -X POST http://localhost:8080/api/lab/gc
```

**Heap used after GC is the number that matters.** Normal apps go back down after GC. A leak keeps a rising floor.

### 5. Take heap dumps

- **Before the crash** (recommended: take two, a few minutes apart, so you can compare them):
  ```bash
  ./scripts/heap-dump.sh early
  ./scripts/heap-dump.sh later
  ```
  Or manually: `jcmd` (lists Java processes), then `jcmd <pid> GC.heap_dump C:\path\to\dumps\heap1.hprof`
- **At the crash**: the JVM writes `dumps/java_pid<pid>.hprof` automatically when the `OutOfMemoryError` happens.

### 6. Analyse with Eclipse MAT

Open the `.hprof` file in MAT (*File > Open Heap Dump*) and follow **[docs/MAT-GUIDE.md](docs/MAT-GUIDE.md)**.

### 7. Run the fixed version and compare

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=fixed
```

Run the same load script. The heap now stays flat: the cache stays at 200 entries, ThreadLocals are cleared, and the meter count stays at 8.

---

## Rough time to OOM (256 MB heap)

| Scenario | Each request leaks | Rough time with the default script delay |
|----------|--------------------|--------------------------------|
| `cache` | ~100 KB (`lab.report-size-kb`) | ~2 to 4 minutes |
| `threadlocal` | ~50 KB (`lab.audit-snapshot-kb`) | ~4 to 8 minutes |
| `metrics` | ~2,000 meters per request | ~2 to 5 minutes |

These are estimates; your machine and JVM will differ. Want it slower and more "production-like"? Increase the script delay, or lower the payload sizes in `application.yml`.

---

## Endpoints

| Method | URL | Purpose |
|--------|-----|---------|
| GET | `/api/lab/status` | Heap usage and how much each scenario is holding |
| POST | `/api/lab/gc` | Request a full GC, then return status (see the "after GC" floor) |
| GET | `/api/reports/{customerId}?from=&to=` | Leak 1: report cache |
| GET | `/api/audit/ping` | Leak 2: ThreadLocal audit filter |
| POST | `/api/orders/simulate?count=1000` | Leak 3: metrics with high-cardinality tags |
| GET | `/actuator/metrics/jvm.memory.used?tag=area:heap` | Heap metric from Micrometer |
| GET | `/actuator/heapdump` | Downloads a heap dump (lab only!) |
| GET | `/actuator/threaddump` | Thread dump |

> ⚠️ `heapdump` and `threaddump` are exposed only because this is a local lab. A heap dump contains everything in memory, including passwords and tokens. Never expose these endpoints in a real application.

---

## Docker (optional)

```bash
docker build -t heap-leak-lab .

# Linux/macOS
docker run --rm -p 8080:8080 -v "$(pwd)/dumps:/app/dumps" heap-leak-lab
# Windows PowerShell
docker run --rm -p 8080:8080 -v "${PWD}/dumps:/app/dumps" heap-leak-lab

# Fixed version
docker run --rm -p 8080:8080 -e SPRING_PROFILES_ACTIVE=fixed heap-leak-lab
```

The image uses `-XX:+ExitOnOutOfMemoryError`: after writing the heap dump, the JVM exits, like you want in production. In Kubernetes the pod would restart.

### Bonus experiment: Java OOM vs container OOMKilled

Give the JVM a heap that is **bigger than the container memory limit**:

```bash
docker run --rm -p 8080:8080 -m 300m -e JAVA_OPTS="-Xmx512m" heap-leak-lab
```

Run the `cache` load test. This time **no heap dump** is written. The Linux kernel kills the container (`docker ps -a` shows exit code **137**). In Kubernetes this is `OOMKilled`. Lesson: always size the heap below the container limit (for example `-XX:MaxRAMPercentage=75`) and leave room for metaspace, thread stacks and direct memory.

---

## What to say in an interview

1. Confirm it is a leak: **heap used after GC** keeps rising over time (GC logs, `jvm.memory.used`).
2. Make sure you get evidence: `-XX:+HeapDumpOnOutOfMemoryError`, plus `jcmd <pid> GC.heap_dump` before the crash. Take two dumps and compare them.
3. Analyse in MAT: Leak Suspects, Dominator Tree, Path to GC Roots, Histogram comparison.
4. Name the cause and the fix: unbounded cache → bounded Caffeine; ThreadLocal → `remove()` in `finally`; metric tags → low-cardinality tags + `MeterFilter`.
5. Verify: run the fix under the same load and show a flat after-GC heap.
