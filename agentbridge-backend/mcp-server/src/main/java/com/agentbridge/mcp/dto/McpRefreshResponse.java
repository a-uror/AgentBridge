package com.agentbridge.mcp.dto;

import java.util.List;

public class McpRefreshResponse {

    private String status;
    private String message;
    private int totalTools;
    private int added;
    private int removed;
    private List<String> addedNames;
    private List<String> removedNames;
    private List<String> updated;
    private String lastRefreshed;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getTotalTools() {
        return totalTools;
    }

    public void setTotalTools(int totalTools) {
        this.totalTools = totalTools;
    }

    public int getAdded() {
        return added;
    }

    public void setAdded(int added) {
        this.added = added;
    }

    public int getRemoved() {
        return removed;
    }

    public void setRemoved(int removed) {
        this.removed = removed;
    }

    public List<String> getAddedNames() {
        return addedNames;
    }

    public void setAddedNames(List<String> addedNames) {
        this.addedNames = addedNames;
    }

    public List<String> getRemovedNames() {
        return removedNames;
    }

    public void setRemovedNames(List<String> removedNames) {
        this.removedNames = removedNames;
    }

    public List<String> getUpdated() {
        return updated;
    }

    public void setUpdated(List<String> updated) {
        this.updated = updated;
    }

    public String getLastRefreshed() {
        return lastRefreshed;
    }

    public void setLastRefreshed(String lastRefreshed) {
        this.lastRefreshed = lastRefreshed;
    }
}
