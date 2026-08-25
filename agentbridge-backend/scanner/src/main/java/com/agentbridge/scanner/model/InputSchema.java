package com.agentbridge.scanner.model;

import java.util.List;
import java.util.Map;

public class InputSchema {

    private String type;
    private Map<String, SchemaProperty> properties;
    private List<String> required;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Map<String, SchemaProperty> getProperties() {
        return properties;
    }

    public void setProperties(Map<String, SchemaProperty> properties) {
        this.properties = properties;
    }

    public List<String> getRequired() {
        return required;
    }

    public void setRequired(List<String> required) {
        this.required = required;
    }
}
