package com.agentbridge.mcp.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.json.bind.annotation.JsonbProperty;

import java.util.List;
import java.util.Map;

public class McpToolCallResponse {

    private List<Map<String, Object>> content;

    @JsonbProperty("error")
    @JsonProperty("error")
    private boolean error;

    public List<Map<String, Object>> getContent() {
        return content;
    }

    public void setContent(List<Map<String, Object>> content) {
        this.content = content;
    }

    @JsonbProperty("error")
    @JsonProperty("error")
    public boolean isError() {
        return error;
    }

    public void setError(boolean error) {
        this.error = error;
    }
}
