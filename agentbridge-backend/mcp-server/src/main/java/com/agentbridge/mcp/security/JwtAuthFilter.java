package com.agentbridge.mcp.security;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // SSE endpoint: browsers cannot attach headers to EventSource, so allow
        // unauthenticated reads of the live audit stream for the dashboard.
        // Strip leading slash so the check works regardless of whether the JAX-RS
        // implementation returns "mcp/audit/stream" or "/mcp/audit/stream".
        String path = requestContext.getUriInfo().getPath();
        if (path != null) {
            String normalized = path.startsWith("/") ? path.substring(1) : path;
            if (normalized.startsWith("mcp/audit/stream") || normalized.startsWith("mcp/audit")) {
                return;
            }
        }

        String authHeader = requestContext.getHeaderString("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Missing or invalid Authorization header")
                    .build()
            );
            return;
        }
        
        String token = authHeader.substring(7);
        
        if (token.isBlank()) {
            requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Missing or invalid Authorization header")
                    .build()
            );
            return;
        }
        
        // Full JWT verification is handled by Liberty mpJwt feature via server.xml
    }
}

// Made with Bob
