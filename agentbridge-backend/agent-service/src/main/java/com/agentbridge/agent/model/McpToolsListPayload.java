package com.agentbridge.agent.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class McpToolsListPayload {

    private List<McpListedTool> tools;
    private int count;
    private String lastRefreshed;

    public List<McpListedTool> getTools() {
        return tools;
    }

    public void setTools(List<McpListedTool> tools) {
        this.tools = tools;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public String getLastRefreshed() {
        return lastRefreshed;
    }

    public void setLastRefreshed(String lastRefreshed) {
        this.lastRefreshed = lastRefreshed;
    }
}
