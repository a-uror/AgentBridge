package com.agentbridge.agent;

import com.agentbridge.agent.filter.McpCallerFilter;
import com.agentbridge.agent.model.McpToolsListPayload;
import com.agentbridge.agent.model.ToolCallRequest;
import com.agentbridge.agent.model.ToolCallResponse;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.annotation.RegisterProvider;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.Map;

/**
 * MicroProfile REST Client interface for calling the mcp-server from agent-service.
 *
 * <p>Quarkus auto-generates the implementation at build time. The base URL is
 * configured in {@code application.properties} via
 * {@code quarkus.rest-client."com.agentbridge.agent.McpServerClient".url}.
 *
 * <p>The client automatically injects the shared service token from the
 * {@code MCP_SERVICE_TOKEN} environment variable via Quarkus REST client headers
 * ({@code Authorization: Bearer …}). MCP verifies equality against the same secret.
 *
 * <p>Usage:
 * <pre>{@code
 * @Inject
 * @RestClient
 * McpServerClient mcpServerClient;
 *
 * ToolCallResponse response = mcpServerClient.callTool(requestId, new ToolCallRequest("listOrders", Map.of()));
 * }</pre>
 */
@RegisterRestClient(configKey = "mcp-server-client")
@RegisterProvider(McpCallerFilter.class)
@Path("/mcp")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface McpServerClient {

    /**
     * Calls {@code POST /mcp/tools/list} on the mcp-server.
     *
     * @return the list of registered MCP tool definitions
     */
    @POST
    @Path("/tools/list")
    McpToolsListPayload listTools();

    /**
     * Calls {@code POST /mcp/tools/call} on the mcp-server.
     *
     * @param requestId unique idempotency key (UUID recommended)
     * @param request   the tool name and parameter values
     * @return the tool execution response
     */
    @POST
    @Path("/tools/call")
    ToolCallResponse callTool(
            @HeaderParam("X-Request-ID") String requestId,
            ToolCallRequest request
    );

    /**
     * Calls {@code POST /mcp/refresh} on the mcp-server.
     * Returns refresh statistics (added/removed counts).
     *
     * @return refresh result as a JSON map
     */
    @POST
    @Path("/refresh")
    Map<String, Object> refresh();
}
