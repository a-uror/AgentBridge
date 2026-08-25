package com.agentbridge.agent.tools;

import com.agentbridge.agent.McpServerClient;
import com.agentbridge.agent.ToolCallRecorder;
import com.agentbridge.agent.model.ToolCallRequest;
import com.agentbridge.agent.model.ToolCallResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.service.tool.ToolExecutor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Executes any MCP registry tool by name. Shared by every dynamic {@link ToolSpecification}.
 */
@ApplicationScoped
public class McpDynamicToolExecutor implements ToolExecutor {

    private static final Logger log = LoggerFactory.getLogger(McpDynamicToolExecutor.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Inject
    @RestClient
    McpServerClient mcpServerClient;

    @Inject
    ToolCallRecorder toolCallRecorder;

    @Override
    public String execute(ToolExecutionRequest request, Object memoryId) {
        String toolName = request.name();
        if (toolCallRecorder != null) {
            toolCallRecorder.record(toolName);
        }

        Map<String, Object> arguments = parseArguments(request.arguments());
        log.info("Dynamic MCP tool {} args={}", toolName, arguments.keySet());

        try {
            ToolCallResponse response = mcpServerClient.callTool(
                    UUID.randomUUID().toString(),
                    new ToolCallRequest(toolName, arguments)
            );
            return formatResponse(response);
        } catch (Exception e) {
            log.error("MCP call failed for {}: {}", toolName, e.getMessage(), e);
            return "ERROR: Failed to call " + toolName + " - " + e.getMessage();
        }
    }

    Map<String, Object> parseArguments(String json) {
        if (json == null || json.isBlank() || "{}".equals(json.trim())) {
            return new HashMap<>();
        }
        try {
            Map<String, Object> parsed = objectMapper.readValue(json, MAP_TYPE);
            return parsed != null ? parsed : new HashMap<>();
        } catch (Exception e) {
            log.warn("Could not parse tool arguments JSON: {}", e.getMessage());
            return new HashMap<>();
        }
    }

    static String formatResponse(ToolCallResponse response) {
        if (response == null) {
            return "The tool returned no response. Let the user know something went wrong.";
        }
        String text = response.getText();
        if (response.isError()) {
            String msg = text != null ? text : "unknown error";
            return "Tool call failed. Tell the user in plain English: " + msg;
        }
        if (text == null || text.isBlank()) {
            return "The action completed successfully.";
        }
        return "Tool result (present this data to the user in plain English with ALL details - "
                + "show EVERY field for EVERY item, never truncate or say 'and X more', never show raw JSON): "
                + text;
    }
}
