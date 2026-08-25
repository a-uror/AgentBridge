package com.agentbridge.scanner.model;

/**
 * One property in a tool {@link InputSchema}, including where it is bound
 * on the outgoing HTTP request (PATH / QUERY / BODY / HEADER).
 */
public class SchemaProperty {

    private String type;
    private String description;
    private String location;
    private String example;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getExample() {
        return example;
    }

    public void setExample(String example) {
        this.example = example;
    }
}
