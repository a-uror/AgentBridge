package com.agentbridge.scanner.model;

public class ToolDefinition {

    private String name;
    private String description;
    private InputSchema inputSchema;
    private EndpointMapping endpointMapping;

    // Getters and Setters

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public InputSchema getInputSchema() {
        return inputSchema;
    }

    public void setInputSchema(InputSchema inputSchema) {
        this.inputSchema = inputSchema;
    }

    public EndpointMapping getEndpointMapping() {
        return endpointMapping;
    }

    public void setEndpointMapping(EndpointMapping endpointMapping) {
        this.endpointMapping = endpointMapping;
    }
}

// Made with Bob
