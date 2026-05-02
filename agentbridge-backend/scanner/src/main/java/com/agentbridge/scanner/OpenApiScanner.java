package com.agentbridge.scanner;

import com.agentbridge.scanner.model.ToolDefinition;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;

public class OpenApiScanner {

    private final ToolDefinitionGenerator toolDefinitionGenerator;
    private final ToolValidator toolValidator;
    private final ObjectMapper objectMapper;

    public OpenApiScanner() {
        this.toolDefinitionGenerator = new ToolDefinitionGenerator();
        this.toolValidator = new ToolValidator();
        this.objectMapper = new ObjectMapper();
    }

    public List<ToolDefinition> scan(String openApiJson, String serviceBaseUrl, List<String> allowedBaseUrls) throws Exception {
        // Parse openApiJson into JsonNode
        JsonNode rootNode = objectMapper.readTree(openApiJson);
        
        // Generate candidate tools
        List<ToolDefinition> candidateTools = toolDefinitionGenerator.generateTools(rootNode, serviceBaseUrl);
        
        // Filter through validator
        List<ToolDefinition> validTools = new ArrayList<>();
        for (ToolDefinition tool : candidateTools) {
            if (toolValidator.isValid(tool, allowedBaseUrls)) {
                validTools.add(tool);
            }
        }
        
        return validTools;
    }
}

// Made with Bob
