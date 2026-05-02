package com.agentbridge.scanner;

import com.agentbridge.scanner.model.ToolDefinition;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "integration.tests", matches = "true")
public class ScannerIntegrationTest {

    private final OpenApiScanner scanner = new OpenApiScanner();
    private final String enterpriseBaseUrl = "http://localhost:8090";
    private final List<String> allowedBackends = List.of("http://localhost:8090");

    @Test
    public void scanner_fetchesAndParsesOpenApi() throws Exception {
        // Fetch OpenAPI spec
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:8090/q/openapi?format=json"))
            .GET()
            .build();
        
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        
        // Assert response status
        assertEquals(200, response.statusCode());
        
        // Scan and parse
        List<ToolDefinition> tools = scanner.scan(response.body(), enterpriseBaseUrl, allowedBackends);
        
        // Assert tools
        assertNotNull(tools);
        assertFalse(tools.isEmpty());
        assertTrue(tools.size() >= 4);
        
        // Assert at least one tool has name containing "orders"
        boolean hasOrdersTool = tools.stream()
            .anyMatch(tool -> tool.getName().toLowerCase().contains("orders"));
        assertTrue(hasOrdersTool);
    }

    @Test
    public void scanner_allToolsHaveValidEndpoints() throws Exception {
        // Fetch OpenAPI spec
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("http://localhost:8090/q/openapi?format=json"))
            .GET()
            .build();
        
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        
        // Scan and parse
        List<ToolDefinition> tools = scanner.scan(response.body(), enterpriseBaseUrl, allowedBackends);
        
        // Valid HTTP methods
        Set<String> validMethods = Set.of("GET", "POST", "PUT", "DELETE", "PATCH");
        
        // Validate each tool
        for (ToolDefinition tool : tools) {
            assertNotNull(tool.getEndpointMapping(), "Tool " + tool.getName() + " has null endpoint mapping");
            assertEquals(enterpriseBaseUrl, tool.getEndpointMapping().getServiceUrl(), 
                "Tool " + tool.getName() + " has incorrect service URL");
            assertTrue(validMethods.contains(tool.getEndpointMapping().getMethod()), 
                "Tool " + tool.getName() + " has invalid HTTP method: " + tool.getEndpointMapping().getMethod());
        }
    }
}

// Made with Bob
