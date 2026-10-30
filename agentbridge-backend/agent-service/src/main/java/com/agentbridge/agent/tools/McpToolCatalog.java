package com.agentbridge.agent.tools;

import com.agentbridge.agent.McpServerClient;
import com.agentbridge.agent.model.McpListedTool;
import com.agentbridge.agent.model.McpToolsListPayload;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Cached view of {@code POST /mcp/tools/list}. Re-fetches when
 * {@code lastRefreshed} changes (dashboard refresh) or after an explicit invalidate.
 */
@ApplicationScoped
public class McpToolCatalog {

    private static final Logger log = LoggerFactory.getLogger(McpToolCatalog.class);

    private final Object lock = new Object();
    private volatile Snapshot snapshot;

    @Inject
    @RestClient
    McpServerClient mcpServerClient;

    public List<McpListedTool> list() {
        McpToolsListPayload remote;
        try {
            remote = mcpServerClient.listTools();
        } catch (Exception e) {
            log.warn("Failed to list MCP tools: {}", e.getMessage());
            Snapshot cached = snapshot;
            return cached != null ? cached.tools() : List.of();
        }

        String refreshed = remote.getLastRefreshed();
        List<McpListedTool> tools = remote.getTools() == null ? List.of() : List.copyOf(remote.getTools());

        synchronized (lock) {
            Snapshot cached = snapshot;
            if (cached != null
                    && Objects.equals(cached.lastRefreshed(), refreshed)
                    && cached.tools().size() == tools.size()) {
                return cached.tools();
            }
            snapshot = new Snapshot(refreshed, tools);
            log.info("MCP tool catalog loaded: {} tools (lastRefreshed={})", tools.size(), refreshed);
            return tools;
        }
    }

    public void invalidate() {
        snapshot = null;
    }

    public Map<String, Object> refreshRegistry() {
        Map<String, Object> result = mcpServerClient.refresh();
        invalidate();
        list();
        return result;
    }

    private record Snapshot(String lastRefreshed, List<McpListedTool> tools) {
    }
}
