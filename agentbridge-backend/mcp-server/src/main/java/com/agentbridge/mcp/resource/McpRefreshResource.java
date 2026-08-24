package com.agentbridge.mcp.resource;

import com.agentbridge.mcp.dto.McpRefreshResponse;
import com.agentbridge.mcp.registry.ToolRegistry;
import com.agentbridge.scanner.OpenApiScanner;
import com.agentbridge.scanner.ToolDiffCalculator;
import com.agentbridge.scanner.model.ToolDefinition;
import com.agentbridge.scanner.model.ToolDiff;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.stream.Collectors;

@Path("/mcp")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class McpRefreshResource {

    @Inject
    ToolRegistry toolRegistry;

    private final OpenApiScanner openApiScanner = new OpenApiScanner();
    private final ToolDiffCalculator toolDiffCalculator = new ToolDiffCalculator();

    @Inject
    @ConfigProperty(name = "agentbridge.enterprise.base-url")
    String enterpriseBaseUrl;

    @Inject
    @ConfigProperty(name = "agentbridge.backend.allowlist")
    List<String> allowedBackends;

    private HttpClient httpClient;

    @PostConstruct
    public void init() {
        httpClient = HttpClient.newHttpClient();
    }

    @POST
    @Path("/refresh")
    public McpRefreshResponse refresh() throws Exception {
        // Fetch OpenAPI spec
        String openApiUrl = enterpriseBaseUrl + "/q/openapi?format=json";
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(openApiUrl))
            .GET()
            .build();
        
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        String openApiJson = response.body();

        // Get previous tool names
        List<String> previousNames = toolRegistry.getAllNames();

        // Scan new tools
        List<ToolDefinition> newTools = openApiScanner.scan(openApiJson, enterpriseBaseUrl, allowedBackends);
        List<String> newToolNames = newTools.stream()
            .map(ToolDefinition::getName)
            .collect(Collectors.toList());

        // Calculate diff
        ToolDiff diff = toolDiffCalculator.calculate(previousNames, newToolNames);

        // Clear registry and register all new tools
        toolRegistry.clear();
        toolRegistry.registerAll(newTools);

        McpRefreshResponse refreshResponse = new McpRefreshResponse();
        refreshResponse.setStatus("ok");
        refreshResponse.setMessage("Tools refreshed successfully");
        refreshResponse.setAdded(diff.getAdded() != null ? diff.getAdded().size() : 0);
        refreshResponse.setRemoved(diff.getRemoved() != null ? diff.getRemoved().size() : 0);
        refreshResponse.setAddedNames(diff.getAdded());
        refreshResponse.setRemovedNames(diff.getRemoved());
        refreshResponse.setUpdated(diff.getUpdated());
        refreshResponse.setTotalTools(diff.getTotal());
        refreshResponse.setLastRefreshed(toolRegistry.getLastRefreshed().toString());

        return refreshResponse;
    }
}

