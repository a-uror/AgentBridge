package com.agentbridge.mcp.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.List;
import java.util.Map;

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
        entry.setFlagged(true);
        entry.setErrorType(AuditEntry.ErrorType.SYSTEM_ERROR);
        auditStore.add(entry);
    }

    /**
     * Log validation errors when tool arguments are invalid
     * @param toolName Name of the tool being called
     * @param caller User or service making the call
     * @param requestId Request identifier
     * @param args Raw arguments provided by user
     * @param errors List of validation error messages
     */
    public void logValidationError(String toolName, String caller, String requestId,
                                   Map<String, Object> args, List<String> errors) {
        AuditEntry entry = new AuditEntry();
        entry.setTimestamp(Instant.now().toString());
        entry.setToolName(toolName);
        entry.setCaller(piiRedactor.redact(caller));
        entry.setRequestId(requestId);
        entry.setStatus("VALIDATION_ERROR");
        entry.setDurationMs(0);
        entry.setValidationErrors(errors);
        entry.setUserInputRaw(piiRedactor.redact(args != null ? args.toString() : ""));
        entry.setDetail("Validation failed: " + String.join(", ", errors));
        entry.setFlagged(true);
        entry.setErrorType(AuditEntry.ErrorType.VALIDATION_ERROR);
        auditStore.add(entry);
    }

    /**
     * Log tool execution errors (e.g., API failures, business logic errors)
     * @param toolName Name of the tool that failed
     * @param caller User or service making the call
     * @param requestId Request identifier
     * @param errorMessage Error message from tool execution
     */
    public void logToolError(String toolName, String caller, String requestId, String errorMessage) {
        AuditEntry entry = new AuditEntry();
        entry.setTimestamp(Instant.now().toString());
        entry.setToolName(toolName);
        entry.setCaller(piiRedactor.redact(caller));
        entry.setRequestId(requestId);
        entry.setStatus("TOOL_ERROR");
        entry.setDurationMs(0);
        entry.setDetail(piiRedactor.redact(errorMessage));
        entry.setFlagged(true);
        entry.setErrorType(AuditEntry.ErrorType.TOOL_ERROR);
        auditStore.add(entry);
    }
}
