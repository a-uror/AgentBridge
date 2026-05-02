package com.agentbridge.mcp.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;

@ApplicationScoped
public class AuditLogger {

    @Inject
    AuditStore auditStore;

    @Inject
    PiiRedactor piiRedactor;

    public void logSuccess(String toolName, String caller, String requestId, long durationMs) {
        AuditEntry entry = new AuditEntry();
        entry.setTimestamp(Instant.now().toString());
        entry.setToolName(toolName);
        entry.setCaller(piiRedactor.redact(caller));
        entry.setRequestId(requestId);
        entry.setStatus("SUCCESS");
        entry.setDurationMs(durationMs);
        entry.setDetail("");
        auditStore.add(entry);
    }

    public void logBlocked(String targetUrl, String reason) {
        AuditEntry entry = new AuditEntry();
        entry.setTimestamp(Instant.now().toString());
        entry.setToolName("BLOCKED");
        entry.setCaller("system");
        entry.setRequestId("");
        entry.setStatus("BLOCKED");
        entry.setDurationMs(0);
        entry.setDetail(piiRedactor.redact(reason + ": " + targetUrl));
        auditStore.add(entry);
    }

    public void logError(String toolName, String caller, String requestId, String errorMessage) {
        AuditEntry entry = new AuditEntry();
        entry.setTimestamp(Instant.now().toString());
        entry.setToolName(toolName);
        entry.setCaller(piiRedactor.redact(caller));
        entry.setRequestId(requestId);
        entry.setStatus("ERROR");
        entry.setDurationMs(0);
        entry.setDetail(piiRedactor.redact(errorMessage));
        auditStore.add(entry);
    }
}
