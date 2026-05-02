package com.agentbridge.mcp.audit;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@ApplicationScoped
public class AuditStore {

    private final CopyOnWriteArrayList<AuditEntry> entries = new CopyOnWriteArrayList<>();

    public void add(AuditEntry entry) {
        entries.add(entry);
    }

    public List<AuditEntry> getAll() {
        return entries;
    }

    public List<AuditEntry> getRecent(int limit) {
        int size = entries.size();
        if (size <= limit) {
            return entries;
        }
        int fromIndex = size - limit;
        return entries.subList(fromIndex, size);
    }
}

// Made with Bob
