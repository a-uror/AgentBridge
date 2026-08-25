package com.agentbridge.mcp.security;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Dev-style shared-secret auth for MCP HTTP endpoints.
 *
 * <p>Clients must send {@code Authorization: Bearer <token>} where the token equals
 * {@code agentbridge.service.token} ({@code MCP_SERVICE_TOKEN}). This mirrors
 * enterprise-service's {@code X-Service-Token} check — it is <strong>not</strong> JWT
 * verification. Real JWT (issuer / signature / expiry) is a later productization step.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
@ApplicationScoped
public class BearerTokenAuthFilter implements ContainerRequestFilter {

    @Inject
    @ConfigProperty(name = "agentbridge.service.token", defaultValue = "dev-service-token")
    String serviceToken;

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

        String token = authHeader.substring("Bearer ".length()).trim();
        if (token.isEmpty() || !token.equals(serviceToken)) {
            requestContext.abortWith(
                Response.status(Response.Status.UNAUTHORIZED)
                    .entity("Invalid bearer token")
                    .build()
            );
        }
    }
}
