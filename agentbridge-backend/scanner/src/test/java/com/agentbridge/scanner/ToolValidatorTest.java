package com.agentbridge.scanner;

import com.agentbridge.scanner.model.EndpointMapping;
import com.agentbridge.scanner.model.ToolDefinition;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ToolValidatorTest {

    private static final List<String> ALLOWED_URLS = List.of("http://localhost:8090");

    @Test
    public void validTool_passes() {
        ToolValidator validator = new ToolValidator();
        ToolDefinition tool = buildTool("listOrders", "GET", "/orders", "http://localhost:8090");
        assertTrue(validator.isValid(tool, ALLOWED_URLS));
    }

    @Test
    public void badMethod_fails() {
        ToolValidator validator = new ToolValidator();
        ToolDefinition tool = buildTool("badtool", "CONNECT", "/orders", "http://localhost:8090");
        assertFalse(validator.isValid(tool, ALLOWED_URLS));
    }

    @Test
    public void nullEndpoint_fails() {
        ToolValidator validator = new ToolValidator();
        ToolDefinition tool = new ToolDefinition();
        tool.setName("nullendpoint");
        tool.setEndpointMapping(null);
        assertFalse(validator.isValid(tool, ALLOWED_URLS));
    }

    @Test
    public void pathTraversal_fails() {
        ToolValidator validator = new ToolValidator();
        ToolDefinition tool = buildTool("traversal", "GET", "/orders/../admin", "http://localhost:8090");
        assertFalse(validator.isValid(tool, ALLOWED_URLS));
    }

    @Test
    public void urlNotInAllowlist_fails() {
        ToolValidator validator = new ToolValidator();
        ToolDefinition tool = buildTool("eviltool", "GET", "/orders", "http://evil.com");
        assertFalse(validator.isValid(tool, ALLOWED_URLS));
    }

    private ToolDefinition buildTool(String name, String method, String path, String serviceUrl) {
        EndpointMapping mapping = new EndpointMapping();
        mapping.setMethod(method);
        mapping.setPath(path);
        mapping.setServiceUrl(serviceUrl);

        ToolDefinition tool = new ToolDefinition();
        tool.setName(name);
        tool.setEndpointMapping(mapping);

        return tool;
    }
}

// Made with Bob
