package com.gowtham.heaplab.leak.threadlocal;

import com.gowtham.heaplab.lab.LabProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * LEAK #2 - ThreadLocal that is never cleared.
 *
 * <p>The developer planned to "flush the audit entries to the database at the end of the request",
 * but the clear() call is missing. Each Tomcat thread keeps every entry it has ever handled.
 *
 * <p>In Eclipse MAT: the path to GC root goes through a Thread ("http-nio-8080-exec-N")
 * -> threadLocals -> ThreadLocalMap -> ArrayList of AuditEntry.
 */
@Component
@Profile("!fixed")
public class LeakyAuditFilter extends AuditFilterSupport {

    public LeakyAuditFilter(LabProperties properties) {
        super(properties.auditSnapshotKb());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        RequestAuditContext.add(newEntry(request));
        chain.doFilter(request, response);
        // BUG: RequestAuditContext.clear() is never called.
    }
}
