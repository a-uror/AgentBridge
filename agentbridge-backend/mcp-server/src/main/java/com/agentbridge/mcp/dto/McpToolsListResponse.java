package com.agentbridge.mcp.dto;

import java.util.List;

public class McpToolsListResponse {

    private List<McpToolListItem> tools;
    private int count;
    private String lastRefreshed;

    public List<McpToolListItem> getTools() {
        return tools;
    }

    public void setTools(List<McpToolListItem> tools) {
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
