package com.agentbridge.mcp.executor;

import com.agentbridge.mcp.audit.AuditLogger;
import com.agentbridge.mcp.dto.McpToolCallRequest;
import com.agentbridge.mcp.dto.McpToolCallResponse;
import com.agentbridge.mcp.registry.ToolRegistry;
import com.agentbridge.mcp.security.BackendGuard;
import com.agentbridge.mcp.security.ServiceTokenInjector;
import com.agentbridge.mcp.security.SsrfGuard;
import com.agentbridge.scanner.model.ToolDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class McpToolExecutor {

    @Inject
    ToolRegistry toolRegistry;

    @Inject
    BackendGuard backendGuard;

    @Inject
    SsrfGuard ssrfGuard;

    @Inject
    ServiceTokenInjector serviceTokenInjector;

    @Inject
    AuditLogger auditLogger;

    private ObjectMapper objectMapper;

    @PostConstruct
    public void init() {
        objectMapper = new ObjectMapper();
    }

    public McpToolCallResponse execute(McpToolCallRequest request, String caller, String requestId) {
        long startTime = System.currentTimeMillis();
        String toolName = request.getToolName();

        try {
            // Get tool from registry
            ToolDefinition tool = toolRegistry.get(toolName);
            if (tool == null) {
                return createErrorResponse("Tool not found: " + toolName);
            }

            // Build service URL
            String serviceUrl = tool.getEndpointMapping().getServiceUrl() + tool.getEndpointMapping().getPath();

            // Validate backend
            try {
                backendGuard.validate(serviceUrl);
            } catch (ForbiddenException e) {
                return createErrorResponse(e.getMessage());
            }

            // Validate SSRF
            try {
                ssrfGuard.validate(serviceUrl);
            } catch (Exception e) {
                return createErrorResponse(e.getMessage());
            }

            // Build HTTP request
            String method = tool.getEndpointMapping().getMethod();
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(serviceUrl));

            // Set method and body
            if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
                String jsonBody = objectMapper.writeValueAsString(request.getArguments());
                requestBuilder.method(method, HttpRequest.BodyPublishers.ofString(jsonBody));
                requestBuilder.header("Content-Type", "application/json");
            } else if ("GET".equals(method)) {
                requestBuilder.GET();
            } else if ("DELETE".equals(method)) {
                requestBuilder.DELETE();
            }

            // Inject service token
            serviceTokenInjector.inject(requestBuilder);

            // Send request
            HttpRequest httpRequest = requestBuilder.build();
            HttpResponse<String> httpResponse = HttpClient.newHttpClient()
                .send(httpRequest, HttpResponse.BodyHandlers.ofString());

            // Build response
            String responseBody = httpResponse.body();
            int statusCode = httpResponse.statusCode();

            McpToolCallResponse response = new McpToolCallResponse();
            response.setContent(List.of(Map.of("type", "text", "text", responseBody)));
            response.setError(statusCode >= 400);

            // Log success
            long duration = System.currentTimeMillis() - startTime;
            auditLogger.logSuccess(toolName, caller, requestId, duration);

            return response;

        } catch (Exception e) {
            auditLogger.logError(toolName, caller, requestId, e.getMessage());
            return createErrorResponse(e.getMessage());
        }
    }

    private McpToolCallResponse createErrorResponse(String errorMessage) {
        McpToolCallResponse response = new McpToolCallResponse();
        response.setContent(List.of(Map.of("type", "text", "text", errorMessage)));
        response.setError(true);
        return response;
    }
}

// Made with Bob
