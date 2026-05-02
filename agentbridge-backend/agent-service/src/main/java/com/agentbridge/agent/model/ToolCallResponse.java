package com.agentbridge.agent.model;

/**
 * Response body returned by POST /mcp/tools/call.
 * Copied from mcp-server to avoid WAR dependency issues.
 */
public class ToolCallResponse {

    private String toolName;
    private boolean success;
    private Object result;
    private long executionTimeMs;
    private String requestId;
    private String errorMessage;

    public static ToolCallResponse success(String toolName, Object result,
                                           long executionTimeMs, String requestId) {
        ToolCallResponse r = new ToolCallResponse();
        r.toolName = toolName;
        r.success = true;
        r.result = result;
        r.executionTimeMs = executionTimeMs;
        r.requestId = requestId;
        return r;
    }

    public static ToolCallResponse failure(String toolName, String errorMessage,
                                           long executionTimeMs, String requestId) {
        ToolCallResponse r = new ToolCallResponse();
        r.toolName = toolName;
        r.success = false;
        r.executionTimeMs = executionTimeMs;
        r.requestId = requestId;
        r.errorMessage = errorMessage;
        return r;
    }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public Object getResult() { return result; }
    public void setResult(Object result) { this.result = result; }

    public long getExecutionTimeMs() { return executionTimeMs; }
    public void setExecutionTimeMs(long executionTimeMs) { this.executionTimeMs = executionTimeMs; }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}

// Made with Bob
