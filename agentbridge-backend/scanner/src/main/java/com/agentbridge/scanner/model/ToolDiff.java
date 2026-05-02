package com.agentbridge.scanner.model;

import java.util.List;

public class ToolDiff {

    private List<String> added;
    private List<String> removed;
    private List<String> updated;
    private int total;

    // Getters and Setters

    public List<String> getAdded() {
        return added;
    }

    public void setAdded(List<String> added) {
        this.added = added;
    }

    public List<String> getRemoved() {
        return removed;
    }

    public void setRemoved(List<String> removed) {
        this.removed = removed;
    }

    public List<String> getUpdated() {
        return updated;
    }

    public void setUpdated(List<String> updated) {
        this.updated = updated;
    }

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }
}

// Made with Bob
