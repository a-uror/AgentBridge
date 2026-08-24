package com.agentbridge.mcp.dto;

import com.agentbridge.scanner.model.InputSchema;
import com.agentbridge.scanner.model.SchemaProperty;
import com.agentbridge.scanner.model.ToolDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class McpToolListMapper {

    private McpToolListMapper() {
    }

    public static McpToolListItem toListItem(ToolDefinition tool) {
        McpToolListItem item = new McpToolListItem();
        item.setName(tool.getName());
        item.setDescription(tool.getDescription());
        item.setOperationId(tool.getName());
        item.setRequiresAuth(true);
        item.setTags(List.of());
        if (tool.getEndpointMapping() != null) {
            item.setHttpMethod(tool.getEndpointMapping().getMethod());
            item.setPath(tool.getEndpointMapping().getPath());
        }
        item.setParameters(toParameters(tool.getInputSchema()));
        return item;
    }

    static List<McpToolParameter> toParameters(InputSchema schema) {
        if (schema == null || schema.getProperties() == null || schema.getProperties().isEmpty()) {
            return List.of();
        }
        List<String> required = schema.getRequired() != null ? schema.getRequired() : List.of();
        List<McpToolParameter> parameters = new ArrayList<>();
        for (Map.Entry<String, SchemaProperty> entry : schema.getProperties().entrySet()) {
            SchemaProperty property = entry.getValue();
            McpToolParameter param = new McpToolParameter();
            param.setName(entry.getKey());
            param.setType(property != null && property.getType() != null ? property.getType() : "string");
            param.setDescription(property != null ? property.getDescription() : null);
            param.setLocation(property != null && property.getLocation() != null
                    ? property.getLocation() : "QUERY");
            param.setExample(property != null ? property.getExample() : null);
            param.setRequired(required.contains(entry.getKey()));
            parameters.add(param);
        }
        return parameters;
    }
}
