package com.agentbridge.agent.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class McpListedTool {

    private String name;
    private String description;
    private String httpMethod;
    private String path;
    private List<McpListedParameter> parameters;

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

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public List<McpListedParameter> getParameters() {
        return parameters;
    }

    public void setParameters(List<McpListedParameter> parameters) {
        this.parameters = parameters;
    }
}
