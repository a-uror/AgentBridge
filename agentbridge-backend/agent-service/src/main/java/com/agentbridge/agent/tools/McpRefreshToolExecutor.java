package com.agentbridge.agent.tools;

import com.agentbridge.agent.ToolCallRecorder;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.service.tool.ToolExecutor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * Synthetic tool: re-scan enterprise OpenAPI via MCP refresh and reload the local catalog.
 */
@ApplicationScoped
public class McpRefreshToolExecutor implements ToolExecutor {

    static final String TOOL_NAME = "refreshToolRegistry";

    private static final Logger log = LoggerFactory.getLogger(McpRefreshToolExecutor.class);

    @Inject
    McpToolCatalog catalog;

    @Inject
    ToolCallRecorder toolCallRecorder;

    @Override
    public String execute(ToolExecutionRequest request, Object memoryId) {
        if (toolCallRecorder != null) {
            toolCallRecorder.record(TOOL_NAME);
        }
        log.info("Refreshing MCP tool registry");
        try {
            Map<String, Object> result = catalog.refreshRegistry();
            return "Registry refreshed. " + result;
        } catch (Exception e) {
            log.error("Registry refresh failed: {}", e.getMessage(), e);
            return "ERROR: Failed to refresh tool registry - " + e.getMessage();
        }
    }
}
