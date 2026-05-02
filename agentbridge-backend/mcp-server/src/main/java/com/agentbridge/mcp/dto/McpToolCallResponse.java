package com.agentbridge.mcp.dto;

import java.util.List;
import java.util.Map;

public class McpToolCallResponse {

    private List<Map<String, Object>> content;
    private boolean isError;

    // Getters and Setters

    public List<Map<String, Object>> getContent() {
        return content;
    }

    public void setContent(List<Map<String, Object>> content) {
        this.content = content;
    }

    public boolean isError() {
        return isError;
    }

    public void setError(boolean error) {
        isError = error;
    }
}

// Made with Bob
