package com.agentbridge.agent.model;

import jakarta.validation.constraints.NotBlank;

import java.util.HashMap;
import java.util.Map;

/**
 * Request body for POST /mcp/tools/call.
 * Copied from mcp-server to avoid WAR dependency issues.
 */
public class ToolCallRequest {

    @NotBlank(message = "toolName must not be blank")
    private String toolName;

    private Map<String, Object> parameters = new HashMap<>();

    public ToolCallRequest() {}

    public ToolCallRequest(String toolName, Map<String, Object> parameters) {
        this.toolName = toolName;
        this.parameters = parameters != null ? parameters : new HashMap<>();
    }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public Map<String, Object> getParameters() { return parameters; }
    public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }
}

// Made with Bob
