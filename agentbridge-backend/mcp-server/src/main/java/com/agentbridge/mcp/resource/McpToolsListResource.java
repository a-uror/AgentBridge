package com.agentbridge.mcp.resource;

import com.agentbridge.mcp.registry.ToolRegistry;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;

@Path("/mcp/tools")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
public class McpToolsListResource {

    @Inject
    ToolRegistry toolRegistry;

    @POST
    @Path("/list")
    public Map<String, Object> listTools() {
        return Map.of("tools", toolRegistry.getAll());
    }
}

// Made with Bob
