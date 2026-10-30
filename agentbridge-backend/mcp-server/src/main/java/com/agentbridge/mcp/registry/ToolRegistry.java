package com.agentbridge.mcp.registry;

import com.agentbridge.scanner.model.ToolDefinition;

import jakarta.enterprise.context.ApplicationScoped;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class ToolRegistry {

    /** Volatile so refresh can swap the whole map without exposing an empty registry. */
    private volatile ConcurrentHashMap<String, ToolDefinition> tools = new ConcurrentHashMap<>();
    private volatile Instant lastRefreshed = Instant.EPOCH;

    public void register(ToolDefinition tool) {
        tools.put(tool.getName(), tool);
        lastRefreshed = Instant.now();
    }

    public void registerAll(List<ToolDefinition> toolList) {
        for (ToolDefinition tool : toolList) {
            tools.put(tool.getName(), tool);
        }
        lastRefreshed = Instant.now();
    }

    /**
     * Atomically replaces the entire catalog. Callers never observe an empty map
     * between clear and re-register (unlike {@code clear()} + {@code registerAll()}).
     */
    public void replaceAll(List<ToolDefinition> toolList) {
        ConcurrentHashMap<String, ToolDefinition> next = new ConcurrentHashMap<>();
        if (toolList != null) {
            for (ToolDefinition tool : toolList) {
                next.put(tool.getName(), tool);
            }
        }
        tools = next;
        lastRefreshed = Instant.now();
    }

    public ToolDefinition get(String name) {
        return tools.get(name);
    }

    public List<ToolDefinition> getAll() {
        return new ArrayList<>(tools.values());
    }

    public List<String> getAllNames() {
        return new ArrayList<>(tools.keySet());
    }

    public void clear() {
        tools = new ConcurrentHashMap<>();
    }

    public int size() {
        return tools.size();
    }

    public Instant getLastRefreshed() {
        return lastRefreshed;
    }
}
