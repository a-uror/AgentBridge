package com.agentbridge.mcp.resource;

import com.agentbridge.mcp.dto.McpToolListMapper;
import com.agentbridge.mcp.dto.McpToolsListResponse;
import com.agentbridge.mcp.registry.ToolRegistry;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.time.Instant;
import java.util.stream.Collectors;

@Path("/mcp/tools")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class McpToolsListResource {

    @Inject
    ToolRegistry toolRegistry;

    @POST
    @Path("/list")
    public McpToolsListResponse listTools() {
        McpToolsListResponse response = new McpToolsListResponse();
        response.setTools(toolRegistry.getAll().stream()
                .map(McpToolListMapper::toListItem)
                .collect(Collectors.toList()));
        response.setCount(response.getTools().size());
        Instant refreshed = toolRegistry.getLastRefreshed();
        response.setLastRefreshed(refreshed == null || refreshed.equals(Instant.EPOCH)
                ? null
                : refreshed.toString());
        return response;
    }
}
