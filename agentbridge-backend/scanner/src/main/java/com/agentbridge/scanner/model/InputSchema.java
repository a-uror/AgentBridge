package com.agentbridge.scanner.model;

import java.util.List;
import java.util.Map;

public class InputSchema {

    private String type;
    private Map<String, Object> properties;
    private List<String> required;

    // Getters and Setters

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Map<String, Object> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    public List<String> getRequired() {
        return required;
    }

    public void setRequired(List<String> required) {
        this.required = required;
    }
}

// Made with Bob
