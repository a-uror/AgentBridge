package com.agentbridge.mcp.resource;

import com.agentbridge.mcp.audit.CallerIdentity;
import com.agentbridge.mcp.dto.McpToolCallRequest;
import com.agentbridge.mcp.dto.McpToolCallResponse;
import com.agentbridge.mcp.executor.McpToolExecutor;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.UUID;

@Path("/mcp/tools")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class McpToolsCallResource {

    @Inject
    McpToolExecutor toolExecutor;

    @POST
    @Path("/call")
    public McpToolCallResponse callTool(
            McpToolCallRequest request,
            @HeaderParam("X-Caller") String caller,
            @HeaderParam("X-Request-ID") String requestId) {
        
        String resolvedCaller = CallerIdentity.normalize(caller);
        String resolvedRequestId = (requestId == null || requestId.isBlank())
                ? UUID.randomUUID().toString()
                : requestId;

        return toolExecutor.execute(request, resolvedCaller, resolvedRequestId);
    }
}

