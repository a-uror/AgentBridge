package com.agentbridge.scanner;

import com.agentbridge.scanner.model.EndpointMapping;
import com.agentbridge.scanner.model.InputSchema;
import com.agentbridge.scanner.model.ToolDefinition;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;

public class ToolDefinitionGenerator {

    public List<ToolDefinition> generateTools(JsonNode openApiRoot, String serviceBaseUrl) {
        List<ToolDefinition> result = new ArrayList<>();
        
        JsonNode pathsNode = openApiRoot.get("paths");
        if (pathsNode == null) {
            return result;
        }
        
        Iterator<String> pathNames = pathsNode.fieldNames();
        while (pathNames.hasNext()) {
            String path = pathNames.next();
            JsonNode pathNode = pathsNode.get(path);
            
            String[] methods = {"get", "post", "put", "delete", "patch"};
            for (String method : methods) {
                JsonNode methodNode = pathNode.get(method);
                if (methodNode == null) {
                    continue;
                }
                
                // Build tool name
                String toolName;
                JsonNode operationIdNode = methodNode.get("operationId");
                if (operationIdNode != null && !operationIdNode.isNull()) {
                    toolName = operationIdNode.asText();
                } else {
                    toolName = method + path.replaceAll("[/{}]", "");
                }
                
                // Build description
                String description;
                JsonNode summaryNode = methodNode.get("summary");
                if (summaryNode != null && !summaryNode.isNull()) {
                    description = summaryNode.asText();
                } else {
                    description = "Call " + method.toUpperCase() + " " + path;
                }
                
                // Build EndpointMapping
                EndpointMapping endpointMapping = new EndpointMapping();
                endpointMapping.setMethod(method.toUpperCase());
                endpointMapping.setPath(path);
                endpointMapping.setServiceUrl(serviceBaseUrl);
                
                // Build InputSchema
                InputSchema inputSchema = new InputSchema();
                inputSchema.setType("object");
                inputSchema.setProperties(new HashMap<>());
                inputSchema.setRequired(new ArrayList<>());
                
                // Build ToolDefinition
                ToolDefinition toolDefinition = new ToolDefinition();
                toolDefinition.setName(toolName);
                toolDefinition.setDescription(description);
                toolDefinition.setInputSchema(inputSchema);
                toolDefinition.setEndpointMapping(endpointMapping);
                
                result.add(toolDefinition);
            }
        }
        
        return result;
    }
}

// Made with Bob
