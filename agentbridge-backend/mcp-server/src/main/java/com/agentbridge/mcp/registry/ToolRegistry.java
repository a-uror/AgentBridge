package com.agentbridge.mcp.registry;

import com.agentbridge.scanner.model.ToolDefinition;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@ApplicationScoped
public class ToolRegistry {

    private final ConcurrentHashMap<String, ToolDefinition> tools = new ConcurrentHashMap<>();

    public void register(ToolDefinition tool) {
        tools.put(tool.getName(), tool);
    }

    public void registerAll(List<ToolDefinition> toolList) {
        for (ToolDefinition tool : toolList) {
            register(tool);
        }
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
        tools.clear();
    }

    public int size() {
        return tools.size();
    }
}

// Made with Bob
