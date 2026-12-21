package com.gowtham.heaplab;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Heap Leak Lab.
 *
 * <p>Three realistic memory leaks you can trigger over HTTP, then analyse with Eclipse MAT:
 * <ul>
 *   <li><b>cache</b>       - unbounded cache whose key has no equals/hashCode</li>
 *   <li><b>threadlocal</b> - ThreadLocal on pooled Tomcat threads that is never removed</li>
 *   <li><b>metrics</b>     - Micrometer meters with high-cardinality tags (orderId)</li>
 * </ul>
 * Run with the {@code fixed} profile to get the corrected implementations.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class HeapLeakLabApplication {

    public static void main(String[] args) {
        SpringApplication.run(HeapLeakLabApplication.class, args);
    }
}
