package com.agentbridge.agent.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Request body for POST /mcp/tools/call.
 * Copied from mcp-server to avoid WAR dependency issues.
 */
public class ToolCallRequest {

    private String toolName;

    // Field is named "arguments" to match McpToolCallRequest on the mcp-server side.
    // Using "parameters" previously caused silent null-deserialization → path params lost.
    private Map<String, Object> arguments = new HashMap<>();

    public ToolCallRequest() {}

    public ToolCallRequest(String toolName, Map<String, Object> arguments) {
        this.toolName = toolName;
        this.arguments = arguments != null ? arguments : new HashMap<>();
    }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public Map<String, Object> getArguments() { return arguments; }
    public void setArguments(Map<String, Object> arguments) { this.arguments = arguments; }
}

// Made with Bob
