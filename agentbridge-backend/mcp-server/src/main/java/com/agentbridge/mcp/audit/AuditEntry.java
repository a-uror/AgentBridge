package com.agentbridge.mcp.audit;

import java.util.ArrayList;
import java.util.List;

public class AuditEntry {

    public enum ErrorType {
        VALIDATION_ERROR,
        TOOL_ERROR,
        SYSTEM_ERROR,
        NONE
    }

    private String timestamp;
    private String toolName;
    private String caller;
    private String requestId;
    private String status;
    private long durationMs;
    private String detail;
    
    // Error tracking fields
    private List<String> validationErrors;
    private String userInputRaw;
    private boolean flagged;
    private ErrorType errorType;

    public AuditEntry() {
        this.validationErrors = new ArrayList<>();
        this.flagged = false;
        this.errorType = ErrorType.NONE;
    }

    // Getters and Setters

    public String getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(String timestamp) {
        this.timestamp = timestamp;
    }

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public String getCaller() {
        return caller;
    }

    public void setCaller(String caller) {
        this.caller = caller;
    }

    public String getRequestId() {
        return requestId;
    }

    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }

    public void setValidationErrors(List<String> validationErrors) {
        this.validationErrors = validationErrors;
    }

    public String getUserInputRaw() {
        return userInputRaw;
    }

    public void setUserInputRaw(String userInputRaw) {
        this.userInputRaw = userInputRaw;
    }

    public boolean isFlagged() {
        return flagged;
    }

    public void setFlagged(boolean flagged) {
        this.flagged = flagged;
    }

    public ErrorType getErrorType() {
        return errorType;
    }

    public void setErrorType(ErrorType errorType) {
        this.errorType = errorType;
    }

    /** Derived field — Jackson serialises this as "success": true/false */
    public boolean isSuccess() {
        return "SUCCESS".equals(status);
    }

    /** Alias so the frontend can read executionTimeMs */
    public long getExecutionTimeMs() {
        return durationMs;
    }

    /** Alias so the frontend can read callerSubject */
    public String getCallerSubject() {
        return caller;
    }

    /** Alias so the frontend can read errorMessage */
    public String getErrorMessage() {
        return detail;
    }

    /** Alias so the frontend can read resultSummary */
    public String getResultSummary() {
        return "SUCCESS".equals(status) ? status : null;
    }
}

// Made with Bob
