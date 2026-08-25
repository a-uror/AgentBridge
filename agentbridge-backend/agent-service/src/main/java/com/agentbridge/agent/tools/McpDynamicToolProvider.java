package com.agentbridge.agent.tools;

import com.agentbridge.agent.model.McpListedTool;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.service.tool.ToolProviderRequest;
import dev.langchain4j.service.tool.ToolProviderResult;
import io.quarkus.arc.Unremovable;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Supplies LangChain4j tools from the live MCP registry instead of hardcoded {@code @Tool} methods.
 */
@ApplicationScoped
@Unremovable
public class McpDynamicToolProvider implements ToolProvider {

    private static final Logger log = LoggerFactory.getLogger(McpDynamicToolProvider.class);

    @Inject
    McpToolCatalog catalog;

    @Inject
    McpDynamicToolExecutor mcpExecutor;

    @Inject
    McpRefreshToolExecutor refreshExecutor;

    @Override
    public ToolProviderResult provideTools(ToolProviderRequest request) {
        ToolProviderResult.Builder builder = ToolProviderResult.builder();
        int count = 0;
        for (McpListedTool tool : catalog.list()) {
            if (tool == null || tool.getName() == null || tool.getName().isBlank()) {
                continue;
            }
            if (McpRefreshToolExecutor.TOOL_NAME.equals(tool.getName())) {
                continue;
            }
            builder.add(McpToolSchemaFactory.toSpecification(tool), mcpExecutor);
            count++;
        }
        builder.add(refreshSpecification(), refreshExecutor);
        log.debug("Providing {} MCP tools plus {}", count, McpRefreshToolExecutor.TOOL_NAME);
        return builder.build();
    }

    static ToolSpecification refreshSpecification() {
        return ToolSpecification.builder()
                .name(McpRefreshToolExecutor.TOOL_NAME)
                .description("Re-scan the enterprise OpenAPI spec and reload the MCP tool registry. "
                        + "Use when the user asks to refresh tools or after new APIs are added.")
                .parameters(JsonObjectSchema.builder().additionalProperties(false).build())
                .build();
    }
}
