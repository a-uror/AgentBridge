package com.agentbridge.agent.tools;

import com.agentbridge.agent.model.McpListedParameter;
import com.agentbridge.agent.model.McpListedTool;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Converts a scanned MCP tool list item into a LangChain4j {@link ToolSpecification}.
 */
public final class McpToolSchemaFactory {

    private McpToolSchemaFactory() {
    }

    public static ToolSpecification toSpecification(McpListedTool tool) {
        JsonObjectSchema.Builder parameters = JsonObjectSchema.builder().additionalProperties(false);
        List<String> required = new ArrayList<>();

        if (tool.getParameters() != null) {
            for (McpListedParameter parameter : tool.getParameters()) {
                if (parameter == null || parameter.getName() == null || parameter.getName().isBlank()) {
                    continue;
                }
                addProperty(parameters, parameter);
                if (parameter.isRequired()) {
                    required.add(parameter.getName());
                }
            }
        }
        if (!required.isEmpty()) {
            parameters.required(required);
        }

        return ToolSpecification.builder()
                .name(tool.getName())
                .description(descriptionFor(tool))
                .parameters(parameters.build())
                .build();
    }

    static String descriptionFor(McpListedTool tool) {
        StringBuilder description = new StringBuilder();
        if (tool.getDescription() != null && !tool.getDescription().isBlank()) {
            description.append(tool.getDescription().trim());
        } else {
            description.append("Call the ").append(tool.getName()).append(" enterprise API");
        }
        if (tool.getHttpMethod() != null && tool.getPath() != null) {
            description.append(" [").append(tool.getHttpMethod()).append(' ').append(tool.getPath()).append(']');
        }
        return description.toString();
    }

    private static void addProperty(JsonObjectSchema.Builder parameters, McpListedParameter parameter) {
        String hint = propertyDescription(parameter);
        String type = parameter.getType() == null ? "string" : parameter.getType().toLowerCase(Locale.ROOT);
        switch (type) {
            case "integer", "int", "long" -> parameters.addIntegerProperty(parameter.getName(), hint);
            case "number", "float", "double" -> parameters.addNumberProperty(parameter.getName(), hint);
            case "boolean", "bool" -> parameters.addBooleanProperty(parameter.getName(), hint);
            default -> parameters.addStringProperty(parameter.getName(), hint);
        }
    }

    private static String propertyDescription(McpListedParameter parameter) {
        StringBuilder hint = new StringBuilder();
        if (parameter.getDescription() != null && !parameter.getDescription().isBlank()) {
            hint.append(parameter.getDescription().trim());
        }
        if (parameter.getLocation() != null && !parameter.getLocation().isBlank()) {
            if (!hint.isEmpty()) {
                hint.append(' ');
            }
            hint.append('(').append(parameter.getLocation()).append(')');
        }
        return hint.isEmpty() ? null : hint.toString();
    }
}
