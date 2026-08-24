package com.agentbridge.agent.resource;

import com.agentbridge.agent.McpServerClient;
import com.agentbridge.agent.tools.McpToolCatalog;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;

/**
 * JAX-RS resource that proxies MCP tool-registry operations from the dashboard
 * through the agent-service, keeping a single API surface on port 8081.
 *
 * <p>The dashboard calls these endpoints instead of hitting the Liberty mcp-server
 * directly, which keeps CORS configuration simple and allows the agent-service to
 * add token injection or response transformation later.
 *
 * <p>Endpoints:
 * <pre>
 *   GET  /api/tools    — returns all registered MCP tool definitions
 *   POST /api/refresh  — triggers scanner re-scan, returns diff (added/removed/total)
 * </pre>
 */
@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Tools", description = "MCP tool registry management")
public class ToolsResource {

    private static final Logger log = LoggerFactory.getLogger(ToolsResource.class);

    @Inject
    @RestClient
    McpServerClient mcpServerClient;

    @Inject
    McpToolCatalog mcpToolCatalog;

    /**
     * Returns the current list of registered MCP tool definitions.
     *
     * <p>Proxies to {@code POST /mcp/tools/list} on the Liberty mcp-server.
     *
     * @return 200 with tool list, or 503 if the mcp-server is unreachable
     */
    @GET
    @Path("/tools")
    @Operation(
            summary = "List registered MCP tools",
            description = "Returns all tools currently in the mcp-server tool registry. " +
                          "Each tool includes name, description, HTTP method, path, and parameters."
    )
    public Response getTools() {
        log.debug("GET /api/tools → proxying to mcp-server /mcp/tools/list");
        try {
            return Response.ok(mcpServerClient.listTools()).build();
        } catch (Exception e) {
            log.error("Failed to fetch tools from mcp-server: {}", e.getMessage());
            return Response.status(503)
                    .entity(Map.of("error", "mcp-server unreachable: " + e.getMessage()))
                    .build();
        }
    }

    /**
     * Triggers the mcp-server scanner to re-scan the enterprise-service OpenAPI spec
     * and returns which tools were added, removed, or updated.
     *
     * <p>Proxies to {@code POST /mcp/refresh} on the Liberty mcp-server.
     * The diff response drives the green/red highlight animations in the dashboard.
     *
     * @return 200 with {@code {status, added, removed, totalTools, lastRefreshed}} or 503 on failure
     */
    @POST
    @Path("/refresh")
    @Operation(
            summary = "Refresh the MCP tool registry",
            description = "Re-scans the enterprise-service OpenAPI spec and updates registered tools. " +
                          "Returns the diff (added/removed/total) which drives the dashboard tool panel animation."
    )
    public Response refresh() {
        log.info("POST /api/refresh → triggering mcp-server scanner refresh");
        try {
            Map<String, Object> result = mcpToolCatalog.refreshRegistry();
            return Response.ok(result).build();
        } catch (Exception e) {
            log.error("Failed to trigger mcp-server refresh: {}", e.getMessage());
            return Response.status(503)
                    .entity(Map.of("error", "mcp-server unreachable: " + e.getMessage()))
                    .build();
        }
    }
}
