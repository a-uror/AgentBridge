package com.agentbridge.agent;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-thread list of MCP tool names invoked while handling one chat request.
 *
 * <p>{@link ChatResource} starts a recording window; dynamic MCP executors
 * append names; the chat response copies the snapshot into {@code toolCallsMade}.
 */
@ApplicationScoped
public class ToolCallRecorder {

    private final ThreadLocal<List<String>> calls = new ThreadLocal<>();

    public void begin() {
        calls.set(new ArrayList<>());
    }

    public void record(String toolName) {
        List<String> current = calls.get();
        if (current == null || toolName == null || toolName.isBlank()) {
            return;
        }
        current.add(toolName);
    }

    public List<String> snapshot() {
        List<String> current = calls.get();
        if (current == null || current.isEmpty()) {
            return List.of();
        }
        return List.copyOf(current);
    }

    public void end() {
        calls.remove();
    }
}
