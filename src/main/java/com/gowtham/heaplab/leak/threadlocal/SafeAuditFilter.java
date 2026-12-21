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
 * FIX for leak #2: always clear the ThreadLocal in a finally block,
 * so it is removed even when the request throws an exception.
 */
@Component
@Profile("fixed")
public class SafeAuditFilter extends AuditFilterSupport {

    public SafeAuditFilter(LabProperties properties) {
        super(properties.auditSnapshotKb());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        try {
            RequestAuditContext.add(newEntry(request));
            chain.doFilter(request, response);
            // here the real app would write the entries to the audit table
        } finally {
            RequestAuditContext.clear();
        }
    }
}
