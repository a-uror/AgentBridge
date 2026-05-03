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
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class McpToolExecutor {

    private static final Pattern PATH_PARAM = Pattern.compile("\\{([^/}]+)\\}");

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
    private HttpClient httpClient;

    @PostConstruct
    public void init() {
        objectMapper = new ObjectMapper();
        httpClient = HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofSeconds(10))
                .build();
    }

    public McpToolCallResponse execute(McpToolCallRequest request, String caller, String requestId) {
        long startTime = System.currentTimeMillis();
        String toolName = request.getToolName();

        try {
            // Get tool from registry
            ToolDefinition tool = toolRegistry.get(toolName);
            if (tool == null) {
                String errorMsg = "Tool '" + toolName + "' not found in registry. Available tools: " +
                                  String.join(", ", toolRegistry.getAllNames());
                auditLogger.logError(toolName, caller, requestId, errorMsg);
                return createErrorResponse(errorMsg);
            }

            String method = tool.getEndpointMapping().getMethod();
            String pathTemplate = tool.getEndpointMapping().getPath();
            Map<String, Object> args = request.getArguments() != null
                    ? new HashMap<>(request.getArguments())
                    : new HashMap<>();

            // Validate required parameters and collect validation errors
            List<String> validationErrors = new ArrayList<>();
            
            // Substitute {name} placeholders in the path with values from args.
            // Args consumed by the path are removed so they aren't double-sent in the body.
            String resolvedPath = pathTemplate;
            Matcher m = PATH_PARAM.matcher(pathTemplate);
            while (m.find()) {
                String paramName = m.group(1);
                Object value = args.get(paramName);
                if (value == null) {
                    validationErrors.add("Missing required path parameter: " + paramName);
                } else {
                    args.remove(paramName);
                    resolvedPath = resolvedPath.replace(
                            "{" + paramName + "}",
                            URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8));
                }
            }
            
            // If validation errors exist, log and return error response
            if (!validationErrors.isEmpty()) {
                auditLogger.logValidationError(toolName, caller, requestId,
                                               request.getArguments(), validationErrors);
                return createErrorResponse("Validation failed: " + String.join(", ", validationErrors));
            }

            // Build service URL with substituted path. Query params attach for GET/DELETE.
            String serviceUrl = tool.getEndpointMapping().getServiceUrl() + resolvedPath;
            if (("GET".equals(method) || "DELETE".equals(method)) && !args.isEmpty()) {
                StringBuilder qs = new StringBuilder(serviceUrl.contains("?") ? "&" : "?");
                boolean first = true;
                for (Map.Entry<String, Object> e : args.entrySet()) {
                    if (!first) qs.append("&");
                    qs.append(URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8))
                      .append("=")
                      .append(URLEncoder.encode(String.valueOf(e.getValue()), StandardCharsets.UTF_8));
                    first = false;
                }
                serviceUrl += qs.toString();
            }

            // Validate backend
            try {
                backendGuard.validate(serviceUrl);
            } catch (ForbiddenException e) {
                String errorMsg = "Backend validation failed for " + toolName + ": " + e.getMessage();
                auditLogger.logError(toolName, caller, requestId, errorMsg);
                return createErrorResponse(errorMsg);
            }

            // Validate SSRF
            try {
                ssrfGuard.validate(serviceUrl);
            } catch (Exception e) {
                String errorMsg = "SSRF validation failed for " + toolName + ": " + e.getMessage();
                auditLogger.logError(toolName, caller, requestId, errorMsg);
                return createErrorResponse(errorMsg);
            }

            // Build HTTP request
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(serviceUrl));

            // Set method and body. Path params have already been removed from args.
            if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method)) {
                String jsonBody = objectMapper.writeValueAsString(args);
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
            HttpResponse<String> httpResponse = httpClient
                .send(httpRequest, HttpResponse.BodyHandlers.ofString());

            // Build response
            String responseBody = httpResponse.body();
            int statusCode = httpResponse.statusCode();

            McpToolCallResponse response = new McpToolCallResponse();
            
            if (statusCode >= 400) {
                // Enhanced error message for failed requests
                String errorMsg = "HTTP " + statusCode + " from " + toolName + ": " + responseBody;
                response.setContent(List.of(Map.of("type", "text", "text", errorMsg)));
                response.setError(true);
                // Use logToolError for HTTP errors from the backend service
                auditLogger.logToolError(toolName, caller, requestId, errorMsg);
            } else {
                response.setContent(List.of(Map.of("type", "text", "text", responseBody)));
                response.setError(false);
                // Log success
                long duration = System.currentTimeMillis() - startTime;
                auditLogger.logSuccess(toolName, caller, requestId, duration);
            }

            return response;

        } catch (Exception e) {
            String errorMsg = "Exception executing " + toolName + ": " + e.getClass().getSimpleName() + " - " + e.getMessage();
            auditLogger.logError(toolName, caller, requestId, errorMsg);
            return createErrorResponse(errorMsg);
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
